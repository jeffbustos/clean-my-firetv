# Fire TV remote shortcuts

- The **Amazon Live TV** tile is first in the row below the NYC dock. It opens the original Fire TV guide, which was verified on the Stick with a populated Pluto TV schedule.
- The **TV-icon button above the gear** is assigned to the custom Live TV app. The old Amazon-guide redirect still works as a fallback while the remote is using its stock key map.
- **Prime Video** opens the installed standalone Prime Video app, **Peacock** opens Peacock, and **Headphones** opens Spotify.
- The key map for remote 0171:0425, revision 0060, changes four scan codes. TV 362 becomes F12, Headphones 640 becomes F9, Prime Video 745 becomes F10, and Peacock 747 becomes F11. The shortcut matches both the scan code and mapped key, plus the remote vendor and product. Fire OS rereads the map when the remote reconnects.

CleanYourTV routes these buttons through Home when visible for a faster launch. The helper handles them while another app is open.

## Restore

1. Install CleanYourTV 3.6 or newer, the custom Live TV app, and Live TV Remote Shortcut 1.3 or newer.
2. Ensure `com.amazon.tv.livetv` is installed for user 0 so that the Amazon Live TV tile can open its guide.
3. Enable Live TV Remote Shortcut in accessibility settings. The service is `local.jeff.livetvbutton/.LiveTvRedirectService`. After an APK upgrade, toggle this service off and on if Fire OS has cached the old key-filter settings.
4. With the existing temporary root session, copy the supplied `Vendor_0171_Product_0425_Version_0060.kl` to `/data/system/devices/keylayout/`. The file is owned by root, mode 0644, and uses the default context for that directory. Reconnect the remote.
5. The tile’s component is `local.jeff.livetvbutton/.AmazonGuideActivity`. Move it below the dock in CleanYourTV if restoring a fresh Home layout.

The shortcut and key map are stored on the Stick. Root was used to write the key map and place the tile. The original system key map remains on the system partition. To undo the direct map, remove the version-specific file from the data directory and reconnect the remote.
