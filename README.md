# Pocket Tools

A personal Android app for small utilities. The first one solves a Google Photos storage problem.

## The problem

Phone videos are huge. One 10-minute 4K clip can be 4 GB, and with Google Photos backup on, it
fills both the phone and your cloud storage.

Shrinking old videos is harder than it sounds:

- **Deleting from your gallery or a file app is not enough.** In our test, the copy in the cloud stayed.
- **Overwriting the file on the phone does not help.** The large original stays in the cloud, and
  the small file is uploaded as a second video.
- **Apps cannot delete your existing Google Photos items for you.** Only you can, inside Google Photos.
- **Storage saver and turning backup off** were not acceptable here: backup stays on, and only
  chosen videos get smaller.
- **A normal compressor creates a "new" video** with today's date and another name, so it lands in
  the wrong place in your timeline.

## The solution

1. Share a video from Google Photos to Pocket Tools and pick a quality.
2. The app makes a small HEVC copy with the phone's hardware encoder and checks it.
3. You delete the original in Google Photos. This removes it from the cloud and the phone.
4. The app puts the small copy at the same path, with the same name and date.
5. Google Photos backs it up, and it appears where the old one was in your timeline.

On the phone this was built for, a 4.1 GB video became 361 MB and a 3.1 GB video became 232 MB.

## Good to know

- The small video is a new item to Google Photos: albums, favourite mark, caption, comments and
  shared links are not kept.
- The app never deletes your original. It stays in the Google Photos trash for 60 days. **Do not
  empty the trash until the small video shows "Backed up".** The app cannot see your cloud.
- Compression is lossy.
- Early version, used on one phone (Android 17). Try it on unimportant videos first.
- HDR, slow motion (120 fps and above), non-MP4 files and files with several audio tracks are refused.
- The app has no internet permission.

## Development

See [docs/DESIGN.md](docs/DESIGN.md) and [docs/DECISIONS.md](docs/DECISIONS.md).

- Phone build: `./gradlew :app:assembleDebug`
- Tests: `./gradlew :tools:video-shrink:jvmTest`
- Render every screen: `./gradlew :render:run`

The bundled Inter font is under the SIL Open Font License 1.1
(Copyright The Inter Project Authors, https://github.com/rsms/inter).
