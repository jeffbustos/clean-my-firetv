package local.jeff.settingsshortcut;
import android.app.Activity; import android.os.Bundle; import android.content.Intent; import android.content.ComponentName; import android.widget.*; import android.view.*;
public class MainActivity extends Activity {
 public void onCreate(Bundle state){super.onCreate(state);LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(70,45,70,45);layout.setBackgroundColor(0xff101820);
 TextView title=new TextView(this);title.setText("Device Settings Shortcut");title.setTextSize(28);title.setTextColor(-1);layout.addView(title);
 TextView note=new TextView(this);note.setText("Opens an existing system page. No settings are changed automatically. In Device & Software, look for Developer Options, then ADB Debugging.");note.setTextSize(18);note.setTextColor(-1);layout.addView(note);
 add(layout,"Open Device & Software","com.amazon.tv.settings.v2","com.amazon.tv.settings.v2.tv.device.DeviceActivity");
 Button standard=new Button(this);standard.setText("Try Android Developer Options");standard.setOnClickListener(v->open(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS")));layout.addView(standard);
 add(layout,"Try older Fire TV Developer Options","com.amazon.tv.settings","com.amazon.tv.settings.tv.BuellerDevelopmentSettingsActivity");
 setContentView(layout);layout.getChildAt(2).requestFocus();}
 void add(LinearLayout l,String label,String pkg,String cls){Button b=new Button(this);b.setText(label);b.setOnClickListener(v->open(new Intent().setComponent(new ComponentName(pkg,cls))));l.addView(b);}
 void open(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"This shortcut is unavailable: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}}
}
