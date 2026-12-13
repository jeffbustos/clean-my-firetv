package local.jeff.livetvbutton;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public final class LiveTvRedirectService extends AccessibilityService {
    private static final String TAG = "LiveTvRemoteShortcut";
    private static final String CUSTOM_LIVE_TV = "local.jeff.livetv";
    private static final String STOCK_PACKAGE = "com.amazon.tv.livetv";
    private static final String STOCK_GUIDE = "com.amazon.tv.livetv.guide.GuideActivity";

    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean opening;
    private static long allowGuideUntil;
    private int allowedGuideWindow = -1;

    static void allowNextAmazonGuide() {
        allowGuideUntil = SystemClock.uptimeMillis() + 5000;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        InputDevice device = event.getDevice();
        if (device == null || device.getVendorId() != 0x0171 || device.getProductId() != 0x0425) {
            return false;
        }
        String target = shortcutPackage(event);
        if (target == null) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            String action = CUSTOM_LIVE_TV.equals(target) ? "local.jeff.livetvbutton.OPEN_LIVE_TV"
                    : "local.jeff.livetvbutton.OPEN_REMOTE_APP";
            Intent request = new Intent(action)
                    .setPackage("com.gathin.tvhome")
                    .putExtra("package", target)
                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY);
            sendOrderedBroadcast(request, null, new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (getResultCode() != Activity.RESULT_OK) openApp(target);
                }
            }, main, Activity.RESULT_CANCELED, null, null);
        }
        return true;
    }

    private static String shortcutPackage(KeyEvent event) {
        switch (event.getScanCode()) {
            case 362: return event.getKeyCode() == KeyEvent.KEYCODE_F12 ? CUSTOM_LIVE_TV : null;
            case 640: return event.getKeyCode() == KeyEvent.KEYCODE_F9 ? "com.spotify.tv.android" : null;
            case 745: return event.getKeyCode() == KeyEvent.KEYCODE_F10 ? "com.amazon.amazonvideo.livingroom" : null;
            case 747: return event.getKeyCode() == KeyEvent.KEYCODE_F11 ? "com.peacock.peacockfiretv" : null;
            default: return null;
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence packageName = event.getPackageName();
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || packageName == null || !STOCK_PACKAGE.contentEquals(packageName)) {
            return;
        }

        CharSequence windowClass = event.getClassName();
        if (opening || windowClass == null || !STOCK_GUIDE.contentEquals(windowClass)) {
            return;
        }

        if (SystemClock.uptimeMillis() < allowGuideUntil) {
            allowGuideUntil = 0;
            allowedGuideWindow = event.getWindowId();
        }
        if (event.getWindowId() == allowedGuideWindow) {
            return;
        }

        opening = true;
        boolean dismissed = performGlobalAction(GLOBAL_ACTION_BACK);
        main.postDelayed(this::openLiveTv, dismissed ? 180 : 0);
    }

    private void openLiveTv() {
        opening = false;
        openApp(CUSTOM_LIVE_TV);
    }

    private void openApp(String pkg) {
        Intent target = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
        if (target == null) return;
        try {
            startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (ActivityNotFoundException | SecurityException error) {
            Log.w(TAG, "Unable to open shortcut target " + pkg, error);
        }
    }

    @Override
    public void onInterrupt() {
    }
}
