# MAGIX Stream — Android

Native Android streaming app for Android phones, including Moto G17. Built with Kotlin, Jetpack Compose and AndroidX Media3.

## Current app features
- MAGIX dark purple/cyan interface and animated 8-second intro.
- Live TV, Discover, Films, Series, TV Guide, Favourites and Profile navigation.
- Multi-source Discover catalogue with Internet Archive Advanced Search and Wikimedia Commons video-file search.
- Source filters for All sources, Internet Archive and Wikimedia Commons.
- Film, TV episode, TV series, documentary and animation categories.
- Each discovery result identifies its source and displays available licence metadata; source pages open for attribution and rights review.
- Discovery results are not automatically playable. No unreviewed result is enabled for in-app playback.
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
- Wikimedia Commons licences vary by file. The API can expose machine-readable licence and attribution fields, but metadata must be checked against the individual file page and licence terms.
- UK film copyright usually lasts until 70 years after the death of the last qualifying principal creative contributor. A US public-domain label does not automatically clear UK rights.
- TMDB provides catalogue metadata and artwork, not film playback. Its free developer API is for non-commercial use and requires attribution. Because MAGIX Stream is planned to use advertising and subscriptions, obtain a commercial licence from TMDB before using its data/images in a revenue-generating release: https://developer.themoviedb.org/docs/faq.
- No pirated streams, paid playlist credentials, DRM circumvention or unauthorised re-hosting.

## Upgrade status
Implemented in this update: multi-source discovery, source filtering, Wikimedia Commons video search with available per-file licence metadata, and source/rights links. Still to implement and test: a maintained, manually cleared playback catalogue; individual UK rights review for each film/episode and exact media file; verified in-app playback URLs; licensed film/series metadata and artwork; Chromecast session UI and remote playback; full per-profile isolation and parental restrictions; server-backed account sync; Google Play Billing and ad SDK with consent/privacy; release signing and Moto G17 device testing.

## Monetisation
The app is intended to have a free tier supported by ads and a premium subscription tier. Billing, ad serving, consent, server-side entitlement validation and consumer disclosures must be completed and tested before any paid public release.

## Open Cinema
The Films tab includes a curated open-film shelf. Big Buck Bunny currently has an in-app playback URL and its credit/licence are shown in the app. Other listed Blender films link to their official project pages until an approved direct playback file is configured. Blender Studio states that, unless notified otherwise, its digital content is available under CC BY 4.0; check each film's own page for any different notice.

The Discover catalogue is for finding material and checking its source. A listing or displayed licence label is not proof that the exact film, edition, audio, file and UK distribution rights are cleared for commercial streaming.

## API and rights references
- Wikimedia Commons API metadata: https://www.mediawiki.org/wiki/API:Imageinfo
- Wikimedia Commons machine-readable licensing metadata: https://commons.wikimedia.org/wiki/Commons:Machine-readable_data
- Blender Studio films: https://studio.blender.org/films/
- Blender Studio terms/licensing: https://studio.blender.org/terms-and-conditions/
- UK copyright duration: https://www.gov.uk/copyright/how-long-copyright-lasts
