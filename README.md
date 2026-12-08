# MAGIX Stream — Android

Native Android streaming app starter using AndroidX Media3 (ExoPlayer).

## Included
- Dark purple/cyan MAGIX interface
- Live TV and Films sections
- Import M3U/M3U8 playlists through Android's document picker
- Add individual HTTPS stream URLs
- In-app HLS/MP4 playback using Media3
- Search, favourites, and local playlist persistence
- GitHub Actions workflow for a debug APK

## Content and licensing
No channel credentials, paid playlists, or pirated streams are included. Add only playlists and URLs you own or are authorised to access. This player does not bypass DRM or provider authentication.

## Build
Open this folder in Android Studio, allow Gradle sync, then run the app on an Android device. GitHub Actions builds app-debug.apk and uploads it as an Actions artifact on pushes to main or manual dispatch.

## First-run test
1. Install the debug APK.
2. Import an authorised .m3u/.m3u8 playlist or add a direct HTTPS HLS/MP4 URL.
3. Tap an entry to play it inside the app.
4. Add films/episodes using direct media URLs you are licensed to stream.

## Planned follow-up
- EPG XMLTV guide
- Android TV / remote navigation
- Cast and picture-in-picture
- Licensed provider integrations and DRM where authorised
- Artwork, genres, watch progress and recommendations
- Release signing and production APK
