# MAGIX Stream — Android

Native Android streaming app for Android phones, including Moto G17. Built with Kotlin, Jetpack Compose and AndroidX Media3.

## Current app features
- MAGIX dark purple/cyan interface and animated 8-second intro.
- Live TV, Discover, Films, Series, TV Guide, Favourites and Profile navigation.
- Discover catalogue backed by Internet Archive Advanced Search, with film, TV episode, documentary and animation categories and official source-page links.
- Rights warning on archive results: discovery metadata does not grant permission to stream; in-app playback remains disabled for unreviewed catalogue items.
- Automatic English-language community playlist sync and M3U/M3U8 import.
- Automatic channel categorisation (News, Sport, Kids, Music, Movies, Documentaries, Entertainment and General).
- In-app HLS/MP4 playback with Media3.
- Local playlist storage, persistent favourites, recently watched history and on-device profile selection.
- Media3 session and Cast dependencies included for the next Chromecast integration step.

## Build
Open this folder in Android Studio with JDK 17 and Android SDK 35, allow Gradle sync, then build the debug APK. GitHub Actions should build and upload an APK artifact on pushes to main if Actions are enabled for the repository.

## Content rights and commercial use
- The English M3U directory is a community index, not a blanket licence. Verify each broadcaster/stream's rights and terms before enabling it in a monetised public release.
- Only add films, series and live streams that you own or are explicitly authorised to distribute/link to in the UK and other territories where the app is offered.
- Internet Archive rights vary by individual item. Verify the specific file, edition and licence before adding it; uploader metadata is not a guarantee.
- TMDB provides catalogue metadata and artwork, not film playback. Its free developer API is for non-commercial use and requires attribution. Because MAGIX Stream is planned to use advertising and subscriptions, obtain a commercial licence from TMDB before using its data/images in a revenue-generating release: https://developer.themoviedb.org/docs/faq.
- No pirated streams, paid playlist credentials, DRM circumvention or unauthorised re-hosting.

## Upgrade status
Implemented in previous updates: Series navigation and episode list, local profile selection, persistent watch history, persistent favourites, and Media3 Cast/session dependencies. Implemented in this update: Internet Archive Discover catalogue with search, category filters and official source-page links.

Implemented in 1.0.3: XMLTV now/next guide screen with editable guide URL, compressed XMLTV support, playlist tvg-id retention and channel matching; Series tab opens the TV episode discovery catalogue. Still to implement and test: stronger series rights verification and in-app playback for individually cleared episodes; licensed film/series metadata and playback-provider integrations; Chromecast session UI and remote playback; full per-profile isolation and parental restrictions; server-backed account sync; Google Play Billing and ad SDK with consent/privacy; release signing and Moto G17 device testing.

## Monetisation
The app is intended to have a free tier supported by ads and a premium subscription tier. Billing, ad serving, consent, server-side entitlement validation and consumer disclosures must be completed and tested before any paid public release.


## Open Cinema

The Films tab includes a curated open-licensed film shelf. Big Buck Bunny can be played inside MAGIX Stream; its credit and CC BY 3.0 licence are shown in the app. Sintel and Tears of Steel link to their official Blender project pages until a verified direct playback file is configured.

The Internet Archive Discover tab remains a discovery catalogue only. A listing there is not proof of distribution rights, so unreviewed items are not automatically playable.

Open-film credits:
- Big Buck Bunny (2008): © copyright 2008, Blender Foundation / www.bigbuckbunny.org — CC BY 3.0.
- Sintel (2010): © copyright Blender Foundation / durian.blender.org — CC BY 3.0.
- Tears of Steel (2012): (CC) Blender Foundation / mango.blender.org — CC BY 3.0.

Licence: https://creativecommons.org/licenses/by/3.0/
