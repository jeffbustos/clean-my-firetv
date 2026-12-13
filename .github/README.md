# Clean My Fire TV

I wanted my Fire TV Stick 4K Max to open to a clean home screen instead of Amazon's ad-filled one, and to reach live TV and my most-used apps in one press. This repository holds the apps and settings I built or adapted for it.

The device is a first-generation Fire TV Stick 4K Max (codename `kara`, model AFTKA) on Fire OS 7.7.1.3. Everything here is sideloaded over ADB. Nothing is published in an app store.

## What's here

| Project | What it does | Based on |
|---|---|---|
| [NYC launcher](https://github.com/jeffbustos/clean-my-firetv/tree/main/Workspace/nyc-launcher) | Replaces the Fire TV home screen. Customized with an NYC theme and my own home-screen layout. Version 3.9. | [CleanYourTV](https://github.com/Gathin23/cleanyourtv) by Gathin (MIT) |
| [Live TV](https://github.com/jeffbustos/clean-my-firetv/tree/main/Workspace/live-tv-standalone) | A standalone live TV app with a channel guide, search, favourites and continuous playback behind the guide. It uses free public streams and listings from iptv-org. Version 1.4.0. | [Idiot Box](https://github.com/da-r-k/idiot-box) v1.0.0 (MIT) |
| [Live TV Remote Shortcut](https://github.com/jeffbustos/clean-my-firetv/tree/main/Workspace/live-tv-button/redirect) | An accessibility service that sends the remote's TV, Prime Video, Peacock and Headphones buttons to the apps I chose. Version 1.3. | My own |
| [Device Settings Shortcut](https://github.com/jeffbustos/clean-my-firetv/tree/main/Workspace/settings-shortcut) | Opens Fire OS's hidden Device & Software and Developer Options pages from the home screen. It changes no settings itself. | My own |
| [Theme library](https://github.com/jeffbustos/clean-my-firetv/tree/main/Workspace/theme-library) | Launcher layouts: NYC After Dark, Aerial, Cinematic, Glass, Minimal and others. | My own |

Two guides explain the remote setup: [the button map](https://github.com/jeffbustos/clean-my-firetv/blob/main/Fire-TV-Remote-Button-Map.md) and [the Live TV shortcut](https://github.com/jeffbustos/clean-my-firetv/blob/main/Live-TV-Remote-Shortcut.md). To free four buttons, I changed four scan codes in the remote's key map (vendor 0171, product 0425). The guide lists the changes. The key map file itself is Amazon's, so it isn't included.

## Building

Each app builds with JDK 17 and Android SDK 34. Point Gradle at your SDK with `ANDROID_HOME` or a `local.properties` file, then run `./gradlew assembleRelease` in the project folder and install the APK with `adb install`. Release builds are signed with your local Android debug key, so later updates must be signed with the same key.

The launcher also includes `build-and-install.sh` (and a PowerShell version) that builds and installs it over Wi-Fi: `TV_HOST=<your Fire TV's IP address> ./build-and-install.sh`.

Installing the apps doesn't need root. Writing the custom key map to the system does, and I used temporary root for that step only.

## What isn't included

Some material stays off GitHub because it's personal, device-specific or someone else's to distribute:

- Device backups, signing keys and diagnostic captures
- Root tools, firmware and boot research
- Amazon's apps and artwork. The launcher's Silk browser tile uses a neutral placeholder here instead of Amazon's wordmark.
- Wallpaper photos. The theme library keeps the layouts and credits, not the images.
- Built APKs

## How it was built

I chose what to build, set the look and behaviour, and tested each version on the Fire Stick before keeping it. AI tools helped with research, scripting, debugging and parts of the app code.

## Credits and ownership

The NYC launcher is a modified version of [CleanYourTV](https://github.com/Gathin23/cleanyourtv) by Gathin, from commit `3c122bc` (November 6, 2026). Its MIT license is in [`CLEANYOURTV-LICENSE.txt`](https://github.com/jeffbustos/clean-my-firetv/blob/main/Workspace/nyc-launcher/CLEANYOURTV-LICENSE.txt), alongside the licenses for its bundled font and icons. Live TV is adapted from [Idiot Box](https://github.com/da-r-k/idiot-box) v1.0.0, and its MIT license is in [`LICENSE`](https://github.com/jeffbustos/clean-my-firetv/blob/main/Workspace/live-tv-standalone/LICENSE). Neither is an official release of the original project.

All other code in this repository is © Jefferson Bustos, all rights reserved. It is public for review and portfolio purposes. No open-source license is granted.
