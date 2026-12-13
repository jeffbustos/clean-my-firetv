# Live TV — standalone US edition

A regular Fire TV app adapted from Idiot Box v1.0.0 (commit 2680620f350cf42915e27d0f0c0339e610137c46).

Version 1.3.1 fixes guide focus after fullscreen channel changes: opening the guide selects the current playback channel and returns its timeline to Now. If a browsing filter excludes that channel, the filter is cleared to reveal it. Matching also uses stable channel identity across playlist URL updates. When a focused failed channel is skipped automatically while the guide is open, selection follows its replacement. On-device checks included a fullscreen change from CBS News Baltimore to CBS News Boston, and returning to the current NBC News NOW broadcast after browsing an excluding Bloomberg search.

Version 1.3 darkens guide rows to 90% opacity, restores the channel-logo/programme/times/progress strip (with a small loading indicator), and adds an explicit top-menu focus route: hold Up anywhere in the guide, or press Up at the first channel. Down from the toolbar returns to the guide. The icon follows the supplied rounded charcoal TV reference, with a white frame and green-to-teal gradient screen; it remains vector artwork at high intrinsic resolution.

Unavailable channels are retried once, then quietly hidden and skipped. Hidden channel identities are saved across app restarts and background playlist updates. Only pressing Refresh clears that list; it restores eligibility for another playback attempt, not a guarantee that the stream works. Startup attempts have an 18-second limit, and pending retries are cancelled when changing channels or leaving the app. Audio-focus denial is not treated as an unavailable channel. A refresh epoch prevents an older failure callback from immediately re-hiding an entry restored by Refresh.

Version 1.3 on-device checks: holding Up from a scrolled guide focused All Channels; the channel information strip was visible during loading; ABC News Live 1 and ABC News Live 10 each produced two playback attempts, then disappeared without a popup; restarting the app retained both hidden entries (1,482 Channels and zero matches for their search); pressing the actual Refresh button restored both search results. The reference-style icon was verified in the user's dock.

Version 1.2 uses charcoal colours and a translucent guide over continuous live video. Playback and the guide share a TextureView and MediaPlayer in one Activity: Back or OK opens the guide from fullscreen; browsing and filtering do not retune the player; selecting a channel starts or switches playback. Back from the guide returns to fullscreen while a channel is playing. Leaving the app releases playback and audio focus.

Sources is available by selecting the CHANNEL GUIDE · US heading, with no separate Sources button. Labels, genres and display titles use consistent capitalization while retaining provider spelling for brands and acronyms. Thinner rows vertically centre single-line titles, two-line titles, logos and fallback numbers using font measurements. The charcoal icon and banner are scalable vector resources, with a 3840×2160 SVG master supplied separately.

Version 1.1 adds an Amazon-style channel guide: a fixed channel column with logos, a shared programme timeline, an orange current-time indicator, and selected-programme details above the grid. Channels with current guide information appear first. Up/Down browses channels; Left/Right browses programme times; Now returns to the current time. Selecting a future programme opens its details with an option to watch the channel's current broadcast.

- Opens from the app library as **Live TV** (`local.jeff.livetv`).
- No HOME role, launcher service, screensaver component, boot receiver, or device setup script.
- Uses the original project's M3U/XMLTV fetching and channel-player code, with a standalone channel browser.
- Defaults to iptv-org's US playlist and iptv-epg.org's US guide. These can be changed under Sources.
- Select a channel to watch. Hold OK or press Menu on a channel to toggle a favourite.
- During playback, Up/Down changes channels. Back returns to the list. Home returns to your existing launcher.
- Programme information and stream availability depend on the external sources; some entries may not play.
- Requests Internet access only. Does not change system picture, sound, network, or home-screen settings.

Build with JDK 17, Android SDK 34, and `./gradlew assembleRelease`. Set your SDK path in local.properties or ANDROID_HOME. The release build uses the local Android debug signing key; updates must use the same signing key as the installed app.

On-device validation: launch from CleanYourTV's app grid, US channel fetch, programme-guide matching, search, add/remove favourite, Sources dialog, and NBC News NOW video playback. The first fetch returned 1,484 channel entries, with guide matches for 307. Counts change with the providers.

The version 1.1 guide was checked on the Fire Stick at 1920×1080: channel scrolling, future-programme selection, future-programme details, search, Now navigation, long-press favourite and Menu unfavourite, and starting NBC News NOW from a currently airing guide cell. Version 1.2 additionally verified hidden-heading Sources access, full-screen/guide toggling, continuous playback while filtering and browsing other channels, and the updated dock artwork. Player snapshots retained audio session 817 while decoded video frames advanced from 630 to 1,416, 4,048 and 11,210 through guide navigation.

Original project: https://github.com/da-r-k/idiot-box/tree/v1.0.0

Original source is distributed under the MIT licence included in LICENSE and packaged in the app assets. This standalone adaptation is not an official Idiot Box release.
