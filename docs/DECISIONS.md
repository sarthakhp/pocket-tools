# Decisions and findings

## 2026-12-30: Phase 0, steps A and B

- Test clip: `DCIM/Camera/VID20261226085631.mp4`, an old backed-up clip the owner offered.
  Mac copy in `phase0/original/` (md5 `339c77649085689587d05521b392c661`, matches the phone).
- Source: HEVC Main 8-bit, 3840x2160 with rotation -90, 59.94 fps, 56 Mbps, BT.709,
  AAC stereo 256 kbps, 22.7 s, 160,561,257 bytes. Camera files are already HEVC (on this clip),
  so the saving comes from resolution and bitrate.
- `DATE_TAKEN` 1798255615000 = file mtime = MP4 `creation_time` (03:26:55 UTC, end of recording).
  The file name holds the start time (08:56:31 IST).
- The clip has no GPS. Location copy is still untested.
- Step B (Mac, libx265, 1080p, 8 Mbps): 23,797,913 bytes, 85% smaller. VMAF 86 against the
  source scaled to 1080p, 67 against the 4K source with the output upscaled.
- ffmpeg lost the rotation flag with `-noautorotate`; restored with `-display_rotation:v:0 -90`.
  The app's verify step must check rotation.
- `creation_time`, `com.android.*` and `com.oplus.*` tags are present in the output.

## 2026-12-30: deleting outside Google Photos does not remove the cloud copy

- Tested: moved the clip to the MediaStore trash over adb (`is_trashed=1`, the way an app
  would). Owner checked: still on photos.google.com. Design section 3 holds.
- Trashed file is renamed `.trashed-<expiry>-<name>`, so the original name is free.
- Restoring (`is_trashed=0`) brought the file back.
- Owner reports that deleting in the phone's gallery app does remove the cloud copy.
  Not tested. It may be a link specific to that app.

## 2026-12-30: Phase 0, steps C and D

- Step C passed. Delete in Google Photos gave `is_trashed=1`, same MediaStore id, file moved to
  `/sdcard/.trash-storage/DCIM/Camera/.trashed-<expiry>-<name>`. Original path free.
- Step D, phone side passed: push to `/sdcard/PocketTools/staging`, set mtime, `mv -n`,
  `scan_file`. New row has `DATE_TAKEN` 1798255615000, orientation 90, 23,797,913 bytes.
- Unexplained: a byte-identical copy of the original appeared at `/sdcard/Random/` at
  16:17 on 2026-12-30, before the placement. The owner made it. Not touched.
- Step D passed: owner confirms the 24 MB file shows as backed up, also on photos.google.com.
- Still open: steps E, F, G and GPS copy.

## 2026-12-30: Phase 0, step G (hardware encode on the phone)

- Clip `VID20261230162437.mp4` (4K60 HEVC, 157.5 MB, 22.3 s, has GPS).
- Media3 1.11.2 Transformer, `c2.qti.hevc.encoder`, 1080p, 8 Mbps VBR: 8.3 s (2.7x real time),
  24.8 MB (84% smaller), VMAF 94 at 1080p.
- Kept without extra code: rotation, `creation_time`, GPS location, `com.android.*` and
  `com.oplus.*` tags, BT.709, audio bitrate, all 1318 frames. Brand changes from mp42 to isom.
- Constant quality is not available through `VideoEncoderSettings` (only VBR and CBR; asking for
  CQ throws). It would need a custom encoder factory.
- Toolchain: AGP 9.5.3, Gradle 9.9.4, compileSdk 36. The Gradle download from GitHub fails from
  Java on this network; the zip was fetched with curl, checksum verified, and placed in the
  wrapper cache.

## 2026-12-30: Phase 0, placing by the app itself

- With all-files access the app set the mtime, did an atomic move out of staging and scanned.
  `DATE_TAKEN` came from the file's metadata, not from the (deliberately different) mtime.

## 2026-12-30: Phase 0, steps E and F

- F, local video: the shared URI embeds the MediaStore URI (percent-encoded). The provider also
  returns `_id`, `_display_name`, `_size`, `_data`, `datetaken`, `orientation`, and the stream is
  the original bytes. Matching method 1 works.
- F, cloud-only video: tested. URI holds `mediakey:/local...` with no MediaStore id, `_data` is null,
  no local match. The stream had the full `_size` (95 MB, 1080p, 2017 clip), not a visibly reduced
  copy. Opening it blocks while Photos downloads, so never open shared streams on the main thread.
- The app (all-files access) sees the trashed original: same id, `is_trashed=1`. Deletion
  detection from the app works.
- E: `ACTION_VIEW` limited to Google Photos opens the exact video. After the owner deleted from
  that view the phone shows it trashed, and the owner confirms it is gone from the cloud.

## 2026-12-30: version 1 build

- Look: two directions rendered (`renders/directions/`). Built with A "Gallery"; the owner has
  not picked yet. Switch in `MainActivity` (`Direction.GALLERY`).
- No Room, no DataStore: each job is a folder `/sdcard/PocketTools/jobs/<id>/` with `job.json` and
  the small copy. These files are the only record, so there is nothing to migrate or rebuild.
- `compileSdk` 37.1 (Compose 1.13 requires it), targetSdk 36.
- Font: Inter (OFL), copied from the local IntelliJ install.
- Signing: a copy of the Mac's debug keystore in `keys/` (not in git). Back it up.
- Sharing several videos lists them to shrink one at a time.
- Constant quality and per-video tuning are not built.
- Render all screens: `./gradlew :render:run` writes `renders/all/`. Tests:
  `./gradlew :tools:video-shrink:jvmTest`. Phone build: `./gradlew :app:assembleDebug`.
- Gradle download workaround: see Phase 0 step G.
