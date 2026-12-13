# Live TV: standalone US edition

A regular Fire TV app adapted from Idiot Box v1.0.0 (commit 2680620f350cf42915e27d0f0c0339e610137c46).

- Opens from the app library as **Live TV** (`local.jeff.livetv`).
- No HOME role, launcher service, screensaver component, boot receiver, or device setup script.
- Uses the original project's M3U/XMLTV fetching and channel-player code, with a standalone channel browser.
- Defaults to iptv-org's US playlist and iptv-epg.org's US guide. You can change them under Sources.
- Select a channel to watch. Hold OK or press Menu on a channel to toggle a favourite.
- During playback, Up/Down changes channels. Back returns to the list. Home returns to your existing launcher.
- Programme information and stream availability depend on the external sources, so some entries may not play.
- Requests Internet access only. It doesn't change system picture, sound, network, or home-screen settings.

## Build

Build with JDK 17, Android SDK 34, and `./gradlew assembleRelease`. Set your SDK path in local.properties or ANDROID_HOME. The release build uses the local Android debug signing key, and updates must use the same key as the installed app.

## Versions

### 1.3.1

Fixes guide focus after a fullscreen channel change. Opening the guide now selects the channel that's playing and returns its timeline to Now. If a browsing filter hides that channel, the app clears the filter. Matching uses a stable channel identity, so it survives playlist URL updates. If the guide is open when a focused channel fails and is skipped, the selection follows its replacement.

Checked on the device: a fullscreen change from CBS News Baltimore to CBS News Boston, and returning to the current NBC News NOW broadcast after a Bloomberg search that excluded it.

### 1.3

Guide rows are darker, at 90% opacity. The channel-logo/programme/times/progress strip is back, with a small loading indicator. To reach the top menu, hold Up anywhere in the guide or press Up at the first channel; Down from the toolbar returns to the guide. The new icon follows the supplied rounded charcoal TV reference, with a white frame and a green-to-teal gradient screen. It's still vector artwork, at a high intrinsic resolution.

The app retries an unavailable channel once, then hides it and skips it without a message. It remembers hidden channels across app restarts and background playlist updates, and only the Refresh button clears the list. Refresh lets those channels be tried again; it doesn't mean their streams work. A channel gets 18 seconds to start, and pending retries are cancelled when you change channels or leave the app. If Android denies audio focus, the channel isn't treated as unavailable. A refresh epoch stops a failure callback from before the refresh from immediately re-hiding a channel that Refresh restored.

Checked on the device:

- Holding Up from a scrolled guide focused All Channels.
- The channel information strip showed during loading.
- ABC News Live 1 and ABC News Live 10 each got two playback attempts, then disappeared without a popup.
- After a restart, both stayed hidden (1,482 Channels, and no results when searching for them).
- Pressing the actual Refresh button brought both back into the search results.
- The new icon showed in the user's dock.

### 1.2

Charcoal colours, and a translucent guide over live video that keeps playing. Playback and the guide share a TextureView and MediaPlayer in one Activity. Back or OK opens the guide from fullscreen. Browsing and filtering don't retune the player, and selecting a channel starts or switches playback. Back from the guide returns to fullscreen while a channel is playing. Leaving the app releases playback and audio focus.

To open Sources, select the CHANNEL GUIDE · US heading; there's no separate Sources button. Labels, genres and display titles use consistent capitalization but keep the provider's spelling for brands and acronyms. Rows are thinner, and font measurements centre single-line titles, two-line titles, logos and fallback numbers vertically. The charcoal icon and banner are scalable vector resources; the 3840×2160 SVG master is supplied separately.

Checked on the device, in addition to the 1.1 checks: opening Sources from the hidden heading, switching between fullscreen and the guide, playback continuing while filtering and browsing other channels, and the updated dock artwork. Player snapshots kept audio session 817 while decoded video frames advanced from 630 to 1,416, 4,048 and 11,210 during guide navigation.

### 1.1

Adds an Amazon-style channel guide: a fixed channel column with logos, a shared programme timeline, an orange current-time indicator, and the selected programme's details above the grid. Channels with current guide information come first. Up/Down browses channels, Left/Right browses programme times, and Now returns to the current time. Selecting a future programme opens its details, with an option to watch what the channel is showing now.

Checked on the Fire Stick at 1920×1080: channel scrolling, selecting a future programme and opening its details, search, Now, long-press favourite and Menu unfavourite, and starting NBC News NOW from a guide cell that was airing.

### First release

Checked on the device: launching from CleanYourTV's app grid, fetching US channels, matching the programme guide, search, adding and removing a favourite, the Sources dialog, and NBC News NOW playback. The first fetch returned 1,484 channel entries, 307 of them with guide matches. The counts change with the providers.

## Credits

Original project: https://github.com/da-r-k/idiot-box/tree/v1.0.0

The original source is distributed under the MIT licence, included in LICENSE and packaged in the app assets. This standalone adaptation is not an official Idiot Box release.
