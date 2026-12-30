# Pocket Tools: design and handoff

Status on 2026-12-30: design only. No code exists. "Pocket Tools" and the package
`com.sarthakhp.pockettools` are placeholder names the owner can change.

Labels used here: **[fact]** checked on the phone or in docs, **[report]** from user reports or
blogs, **[test]** an assumption that Phase 0 must prove.

## 1. What the owner wants

- One personal Android app that holds many small utilities, added over time.
- First utility: shrink selected videos so they stop filling Google Photos storage.
- Google Photos backup stays ON all the time. Never suggest turning it off.
- Google Photos "Storage saver" is rejected. Do not suggest it again.
- Only some videos get shrunk, chosen by the owner, often days or a year after recording.
- Same folder, same file name, same capture date, so Memories keeps working.
- Pointing the app at a video must be easy. Scrolling a picker to an old video is not acceptable.
- Several quality options, good modern compression, optional preview.
- UI must look good and not break. Past AI-built apps had broken margins and misplaced items.
- Fast iteration. No huge test suites and no phone install for each small change.
- Think ahead, so that later changes do not need a rebuild of the app.

Photos (images) come later. They save far less, and careless re-encoding breaks motion photos,
portrait depth and Ultra HDR.

## 2. Measured facts about the phone [fact]

- OnePlus CPH2691, chip SM8650, arm64, Android 17 (SDK 37), OxygenOS 17.
- Screen 1264x2780 at density 560, about 361dp wide. Font scale 1.0. Gesture navigation.
- Google Photos 8.4.0.
- Storage 458 GB, 97% used, only about 15 GB free. Space handling is a core requirement.
- 4356 videos, about 209 GB in total.
- `DCIM/Camera` 4K: 378 videos, 97 GB, median 58 Mbps. This is the main target.
- `DCIM/Camera` 1080p: 395 videos, 47 GB, median 20 Mbps. 720p: 317 videos, 13 GB, 7 Mbps.
- `Download/Quick Share` 4K: 36 videos, 8 GB. `Movies/Large Videos`: 2 videos, 6 GB.
- WhatsApp videos are about 2 Mbps already. Never suggest them.
- Nearly all large videos are SDR. A few are 120, 240 or 480 fps slow motion.
- Hardware encoders: `c2.qti.hevc.encoder`, `c2.qti.hevc.encoder.cq` (constant quality),
  `c2.qti.hevc.encoder.hdr`, `c2.qti.avc.encoder`.
- AV1 encoding exists only in software (`c2.android.av1.encoder`). So use HEVC, not AV1.
- Not checked: whether the camera files are H.264 or HEVC. Find out in Phase 0, because it changes
  the achievable saving.

Mac: M1 Pro, 16 GB, JDK 17, Flutter 3.47.5, Gradle 9.3.1 cached, SDK platforms up to android-36,
IntelliJ installed, no Android Studio, ffmpeg installed.

The phone uses wireless adb. The port changes after reconnects; if the device is missing, ask the
owner for a new `adb connect` address. In zsh, `D="adb -s X shell"; $D cmd` fails because zsh does
not split words. Use a function.

## 3. The core idea: replace flow

Google Photos deletes the cloud copy and the phone copy together. We use that instead of fighting it.

1. In Google Photos the owner opens a video and taps Share, then this app.
2. The owner picks a preset, with an optional preview.
3. The app encodes to a hidden staging folder that Photos cannot see, then verifies the result.
4. The app says "1.1 GB to 240 MB. Now delete the old one in Google Photos."
5. The owner deletes it in Google Photos. That removes the cloud and phone copies.
6. The app notices, then moves the small file to the original path with the original dates.
7. Google Photos backs it up as a new item.

Why this way:
- Overwriting in place while backup is on would leave the 4K original in the cloud and upload a
  second item, because Photos matches only identical bytes [report].
- No API lets an app delete the owner's existing Google Photos items. The owner must tap Delete.
- Before step 5 nothing has changed, so stopping halfway is harmless.

### States of a replace job

`QUEUED -> ENCODING -> VERIFYING -> READY (waiting for delete) -> PLACING -> DONE`

Side states: `FAILED(reason)`, `NOT_WORTH_IT`, `CANCELLED`, `NEEDS_ANSWER(question)`.
Each change is saved before the next action. Every action can run twice without harm.

### Staging folder

- Use `/sdcard/PocketTools/staging/` with a `.nomedia` file. Do NOT use app-private storage:
  uninstalling or clearing the app would delete the only small copy after the original is gone.
- Next to each video, write a small JSON file: original path, name, size, dates, preset, state.
  If the database is lost, the app rebuilds its jobs from these files.
- Same storage volume as the target, so the final move can be an atomic rename.

### Noticing the deletion

- Check on every app open, with a MediaStore content-trigger job, and with a periodic fallback.
  OnePlus kills background apps aggressively, so the check on app open must be enough by itself.
- Original found as trashed in MediaStore (`IS_TRASHED`, file renamed `.trashed-...`): continue [test].
- Original missing with no trash entry: ask, do not place. "Free up space" in Google Photos removes
  the phone copy but keeps the cloud copy, so placing would create a duplicate.
- Original moved or renamed (same size and duration elsewhere): ask.
- Original changed since encoding (size or mtime differs): discard the staged file and re-encode.
- The app cannot see the cloud. If the owner deletes in OnePlus Gallery, the cloud copy stays. The
  READY screen must say "Delete it in Google Photos, not in Gallery".

### Placing the file

1. Recheck that the staged file is complete and the target path is free. Never overwrite.
2. Set the modified time on the staged file, then rename it to the target path.
3. Ask the media scanner to scan it.
4. Confirm that MediaStore shows the expected `DATE_TAKEN`, size and duration. Then mark DONE.

If the target folder is gone, recreate it. If the name is taken, ask.

### What the owner loses, shown before deletion

The small video is a new item to Google: old albums, favourite mark, caption, comments and shared
links are gone. Trash keeps the original for 60 days and likely still counts toward storage until
emptied [report]. Emptying the trash permanently deletes everything in it, so the app must never
present it as a casual step. Trash also keeps the file on the phone, so phone space is not freed at once.

## 4. Pointing to a video

Main way: the share sheet. Accept `ACTION_SEND` and `ACTION_SEND_MULTIPLE` for `video/*`.
Find the real file in this order:

1. Real MediaStore URI embedded in the shared Google Photos URI (percent-encoded
   `content://media/external/video/media/<id>`). Undocumented and may have changed [test].
2. Provider columns: display name plus size.
3. Capture time, duration and resolution read from the shared stream.

Always show the thumbnail, folder, date and size. If there are several matches, let the owner pick. Never guess.
Copy or resolve the URI immediately, since the read permission ends with the receiving activity.

No local match means the video is cloud-only. Photos may share a reduced copy [test]. Show
"Tap Download in Google Photos first, then share again" and do not compress the shared stream.

Second way: in-app finder. Sort by expected saving, jump to a month and year, filter by 4K,
over 500 MB, over 2 minutes, and folder. No endless scrolling by date.

READY screen: a button opens the exact video in Google Photos with `ACTION_VIEW` limited to package
`com.google.android.apps.photos` [test]. Check that deleting from that view removes the cloud copy
too. If it does not, tell the owner to delete from the main Photos screen.

## 5. Compression

Engine: Media3 Transformer with hardware HEVC. Check the current Media3 version and API in its docs
first. Prefer the constant-quality encoder: a still scene shrinks a lot and a busy one keeps detail.
Check whether Transformer exposes that mode or needs a custom encoder factory.

| Preset | Output | Starting point |
|---|---|---|
| Keep 4K | same resolution | about 20 Mbps |
| Balanced (default) | 1080p | about 8 Mbps |
| Small | 1080p | about 4 Mbps |
| Tiny | 720p | about 2 Mbps |
| Custom | resolution, fps, target size | owner chooses |

These numbers are guesses to be tuned, not measured values. Tune once on the Mac: encode about five
varied clips on the phone (still, moving, night, faces, 60 fps), compare with the source using VMAF
(the Mac's ffmpeg has libvmaf, libx265 and libsvtav1), and let the owner judge the results by eye. Scale bitrate for 60 fps. Never upscale.

Per-video tuning: encode three samples of about two seconds, predict size and quality, then choose the
setting. Build this after the simple version works, behind the same interface.

Rules:
- Copy audio without re-encoding. Keep all audio tracks or refuse the file.
- Keep frame rate unless the owner chooses otherwise. Handle variable frame rate.
- Keep rotation, colour information and pixel aspect ratio.
- Saving below 25%: mark NOT_WORTH_IT and delete the staged file.
- Version 1 refuses HDR, Dolby Vision and anything at 120 fps or more, with a clear reason.
- Output is always MP4. If the source is not `.mp4`, refuse in version 1 so the name stays honest.

Metadata to copy: creation time, GPS location, capture fps and any maker tags that can be carried over.
`DATE_TAKEN` is read-only for apps and comes from metadata inside the file [fact]. Transformer may
write the current time by default, so set it explicitly. MP4 time is UTC; test around midnight.
If the source has no embedded date, use the file name date, then the modified time, and show it.

Verify before READY: file opens, duration within 0.2 s, expected resolution, audio track count, first,
middle and last frame decode, date and GPS match.

Preview: about 5 seconds from a busy part. Hold to see the original, release for compressed. Pinch to
zoom. Same position in both. Show size before and after.

Running: foreground service of type `mediaProcessing`, normally limited to 6 hours per 24 [fact].
Handle `onTimeout` by saving state and stopping. One encode at a time. Pause on severe heat, low
battery or low space. Notification shows progress and Cancel. A restarted app restarts the current
encode from zero and keeps the queue.

Space: before each encode require the estimated output plus 2 GB free. Cap READY files at about 5 GB,
then ask the owner to finish the waiting ones. Never delete anything of the owner's to make room.

## 6. Suggestions

No AI. Rank by expected saving from size, duration, resolution and bitrate. Skip favourites, short
clips, WhatsApp, already shrunk files, unsupported formats and items marked "Keep original".
A quiet weekly notification at most, and it can be switched off. Never compress automatically.

Keep a history of every shrunk file so it is not shrunk again. Also write a small marker in the
file's metadata if the muxer allows it, so this survives a reinstall.

## 7. Technology

Kotlin and Jetpack Compose, not Flutter. Most utilities need Android system features, and Flutter
would need Kotlin plus a bridge for each. This was recommended to the
owner, who raised no objection.

- Look up current stable versions of AGP, Kotlin, Compose and Media3. Do not write them from memory.
  Compose 1.13 needs compileSdk 37.1 and Kotlin 2.2 or newer [report].
- minSdk 34 is enough, since there is one phone. Start with targetSdk 36.
- Commit a Gradle wrapper. Use a version catalog.
- Small libraries only: Compose, Media3, Room, DataStore, WorkManager, coroutines. Pass dependencies
  by constructor. No Hilt unless it becomes painful without it.
- Permission: `MANAGE_EXTERNAL_STORAGE`. Its Play Store limits do not matter for a personal app.
  Also notifications, foreground service and battery exemption.
- Use one fixed signing key from day one and back it up. A changed key forces an uninstall.
- Installing over adb still works under developer verification, and India has no enforcement date [report].

## 8. Structure

```
app/                 entry point, home screen, navigation, share-sheet entry, tool registry
ui-kit/              theme tokens and components, no business logic
core/                files, media lookup, job queue, notifications, settings, permissions, log
tools/video-shrink/  ui, domain, data
docs/                this file and DECISIONS.md
```

A tool is one folder plus one registry line. Its contract: id, title, icon, required permissions,
entry screen, optional share types, optional home-card status. A tool may use `core` and `ui-kit`, never
another tool. Ask for permissions when a tool opens, not at app start.

- Do not design a plugin framework. Move code from a tool into `core` only when a second tool needs it.
- Keep decision logic in plain Kotlin with no Android imports: states, suggestions, estimates, matching.
- Put the encoder behind one interface, so per-video tuning or a software encoder can be added later.
- Screens take one state object and send events. They never touch files or the database directly.
- Room schema export is on, with real migrations. Never use destructive migration: a lost job record
  can strand a video.
- If several tools accept the same share type, show a small chooser in the app.
- Keep files small, roughly under 300 lines.
- Keep an in-app log screen with a share button. It makes phone-only bugs cheap to diagnose.

Likely later tools: shrink and share, large-file finder, WhatsApp cleaner, old-screenshot cleaner,
wrong-date fixer, image shrink. The home screen should look right with 1 tool and with 12.

## 9. UI rules

The owner cares about this most after not losing videos.

- Screens use only `ui-kit` components and spacing tokens. No raw dp, colour or font size in a screen.
- About 12 components: screen scaffold, top bar, section, list row, media card, option card, primary
  and secondary button, chip, progress card, empty state, message banner, bottom sheet.
- Handle edge-to-edge insets once, in the scaffold. Gesture bar and keyboard must not cover content.
- One main action per screen, fixed at the bottom, reachable by thumb.
- Every screen has loading, empty, error and full states.
- Plain words. Say "Ready to replace", not "Pending placement".
- Material 3, light and dark. Touch targets at least 48dp.

### Visual standard

The owner saw the Phase 0 probe app and called its look "absolute trash", like an Android app from
10 years ago. The real app must look like a polished app from 2026. Correct margins are not enough.

Never ship: default grey buttons, a heavy coloured title bar, a flat tinted page background, a stack of
identical full-width buttons, numbered debug labels, platform View widgets, or default Material colours.

Aim for:
- Video thumbnails as the main visual. The content brings the colour; the interface stays neutral.
- One accent colour, used only for the main action and for space saved.
- Near-white and near-black surfaces, with depth from subtle tone changes instead of heavy shadows.
- Clear type hierarchy: one large number or title per screen ("6.2 GB saved"), quiet secondary text.
- A deliberate font, bundled with the app. Tabular digits for sizes and progress.
- Generous spacing, consistent rounded corners, one icon family.
- Content runs under transparent system bars, and nothing is ever hidden behind the top bar.
- Short, purposeful motion: thumbnail to detail, progress, and size shrinking from old to new.

Process:
1. Before building all screens, make home and preset picker in two clearly different visual directions,
   with realistic thumbnails and data. Render both to PNG and send them to the owner.
2. The owner picks one. Put its colours, type, shapes and spacing into `ui-kit`.
3. Build the other screens from that. Compare each render with the chosen direction before showing it.

Screens for version 1: home, video finder, preset picker, preview, queue and ready list, job detail,
history, settings and log. Show the owner screenshots of all of them with fake data BEFORE writing
the engine. Changing layout is cheap then.

## 10. Fast development loop

1. Make `ui-kit` and tool UI multiplatform, with Android and desktop targets, so screens run on the
   Mac with fake data and Compose Hot Reload.
2. One command renders every screen state to PNG on the Mac: light, dark, font scale 1.3, 361dp wide,
   and long names. Look at the images yourself before calling UI work done.
3. If the desktop target is not working after about 45 minutes, stop, tell the owner, and use plain
   Android modules with host-side screenshots (for example Roborazzi) instead.
4. Turn on Gradle configuration cache and build cache. Build debug, arm64 only.
5. Automated tests only for: the state machine and placing step (including a crash at each step),
   file matching, estimates and suggestions. No UI tests, no tests of trivial code.
6. Install on the phone when a feature is finished or a batch of changes is ready, not per tweak.
7. Collect small requests and do them in one pass. Time any slow command and fix it once.

## 11. Phase 0: prove the flow before building the app

Use ONE throwaway clip: about 20 seconds of 4K that the owner records and lets back up. Steps B to D
need no app at all.

A. Pull the clip. Record codec, bitrate, all metadata, `DATE_TAKEN` and modified time.
B. Compress it on the Mac with ffmpeg, keep the metadata, and check the date and GPS tags.
C. The owner deletes the clip in Google Photos. Check what the phone shows: trashed or fully gone?
   Is the original name free?
D. Push the small file to the same path, restore the modified time, trigger a scan. Check
   `DATE_TAKEN`. The owner confirms that Photos uploads it and shows the right date and place.
E. With a second clip, open it in Photos through `ACTION_VIEW` over adb. The owner checks whether
   deleting there also removes it at photos.google.com.
F. Build a tiny app with one share receiver. Log what Photos sends for a local and a cloud-only video.
G. With the same tiny app, encode one clip with hardware HEVC. Measure speed, size and metadata.

Stop and report if C or D fails. The design changes in that case.

Memories itself cannot be tested quickly. A correct date in Photos is the available evidence.

## 12. Build order

1. Phase 0, then report.
2. Project skeleton, `ui-kit`, all screens with fake data. Stop for the owner's approval.
3. Engine, share entry, staging, replace flow, history. Test on throwaway clips only.
4. Finder, suggestions, preview.
5. The owner uses it for a week. Fix the collected list in one batch.
6. Per-video tuning, then image shrink or the next utility.

Record each finding and changed decision in `docs/DECISIONS.md`, a few lines each.

## 13. Safety rules

- Losing a video is the only unforgivable bug. If unsure, do nothing and ask.
- The app never deletes or overwrites an original. Only the owner deletes, in Google Photos.
- During development touch only clips the owner recorded for testing. Never modify, move or delete
  any other file on the phone, and never tap Delete in Google Photos for the owner.
- Never empty the Google Photos trash or change backup settings.
- Nothing leaves the phone: no internet permission, no analytics.

## 14. Later risks

- Google may change the shared URI format. The fallbacks in section 4 must work without it.
- Google Photos may start matching visually similar videos. Recheck with one clip after a surprise.
- A future Android may limit all-files access. Keep all file access inside `core`.
- A new phone may have hardware AV1. The encoder interface allows it. Check that Photos and
  WhatsApp can play it before offering it.
- An auto-tapper for batch deletion (accessibility service) is possible but fragile, and it would
  delete things. Do not build it unless the owner asks.
- Before a phone change, finish all READY jobs. Export history to a file.
