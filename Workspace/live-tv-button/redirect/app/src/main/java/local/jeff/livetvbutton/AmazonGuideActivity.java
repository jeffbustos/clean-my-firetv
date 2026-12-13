package local.jeff.livetvbutton;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

public final class AmazonGuideActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LiveTvRedirectService.allowNextAmazonGuide();
        Intent guide = new Intent(Intent.ACTION_VIEW, Uri.parse("livetv://showGuideButtonContent"))
                .setClassName("com.amazon.tv.livetv", "com.amazon.tv.livetv.GuideWrapperActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(guide);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "Amazon Live TV is unavailable", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
