# Pocket Tools

A personal Android app for small utilities. The first one shrinks large videos while keeping their
name, date and place, so Google Photos keeps them where they were. See `docs/DESIGN.md`.

Version 1: not yet tested end to end on a phone. Try it on throwaway clips first.

- Phone build: `./gradlew :app:assembleDebug`
- Tests: `./gradlew :tools:video-shrink:jvmTest`
- Render every screen: `./gradlew :render:run`

The bundled Inter font is under the SIL Open Font License 1.1
(Copyright The Inter Project Authors, https://github.com/rsms/inter).
