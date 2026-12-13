package io.idiotbox;

import android.app.*;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.net.URI;
import java.util.*;

/** Standalone channel browser. There is no Home role, launcher hook, or background service. */
public class LiveLibraryActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final List<Live.Channel> visible=new ArrayList<>();
    private List<Live.Channel> all=Collections.emptyList();
    private ChannelGuideView guide;
    private FrameLayout guideLayer;
    private LiveVideoView video;
    private TextView playbackInfo,previewHint;
    private Live.Channel playingChannel;
    private boolean guideShown=true,consumeGuideOpenUp;
    private final Runnable hideInfo=()->{if(playbackInfo!=null)playbackInfo.setVisibility(View.GONE);};
    private TextView status,detailTitle,detailText,detailLabel;
    private Spinner category;
    private EditText search;
    private Button favourites;
    private boolean onlyFavourites,firstFocus=true,changingCategories;
    private Live.Channel selected;
    private final Runnable poll=new Runnable(){public void run(){
        if(isFinishing() || isDestroyed()) return;
        List<Live.Channel> current=Live.channels(LiveLibraryActivity.this);
        if(current!=all){all=current;updateCategories();filter();}
        updateStatus();
        guide.refreshClock();
        handler.postDelayed(this,Live.fetching()?1000:30000);
    }};

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;
    }
    private GradientDrawable background(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;
    }
    private Button button(String title,Runnable action){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(14);
        android.graphics.drawable.StateListDrawable backgrounds=new android.graphics.drawable.StateListDrawable();
        backgrounds.addState(new int[]{android.R.attr.state_focused},background(0xFFFFA534));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},background(0xFFFFA534));
        backgrounds.addState(new int[]{},background(0xD9323232));b.setBackground(backgrounds);
        b.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{0xFF181818,Color.WHITE}));
        b.setPadding(dp(12),0,dp(12),0);b.setMinimumWidth(0);b.setMinWidth(0);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(36));params.setMargins(dp(4),0,dp(4),0);b.setLayoutParams(params);
        b.setOnClickListener(v->action.run());return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        FrameLayout stage=new FrameLayout(this);stage.setBackgroundColor(0xFF181818);
        video=new LiveVideoView(this);stage.addView(video,new FrameLayout.LayoutParams(-1,-1));
        guideLayer=new FrameLayout(this);guideLayer.addView(new GuideShadeView(this),new FrameLayout.LayoutParams(-1,-1));
        stage.addView(guideLayer,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        guideLayer.addView(root,new FrameLayout.LayoutParams(-1,-1));
        root.setFocusableInTouchMode(true);
        root.setPadding(dp(42),dp(18),dp(42),dp(16));
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Live TV",26,Color.WHITE);title.setTypeface(null,Typeface.BOLD);
        heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView label=text("CHANNEL GUIDE  ·  US",12,0xFFBEBEBE);
        label.setFocusable(true);label.setClickable(true);label.setPadding(dp(10),dp(8),dp(10),dp(8));
        label.setContentDescription("Channel Guide · US · Channel Sources");
        label.setOnClickListener(v->sources());
        label.setOnFocusChangeListener((v,focused)->{label.setTextColor(focused?0xFFFFA534:0xFFBEBEBE);label.setBackground(focused?background(0xC2383838):null);});
        heading.addView(label);root.addView(heading);
        LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(0,dp(6),0,0);root.addView(tools);
        search=new EditText(this);search.setSingleLine(true);search.setHint("Search Channels");search.setTextSize(14);
        search.setTextColor(Color.WHITE);search.setHintTextColor(0xFFBEBEBE);
        tools.addView(search,new LinearLayout.LayoutParams(0,dp(44),1));
        favourites=button("All Channels",()->{onlyFavourites=!onlyFavourites;favourites.setText(onlyFavourites?"★ Favourites":"All Channels");filter();});
        tools.addView(favourites);
        tools.addView(button("Now",()->{guide.goToNow();guide.requestFocus();}));
        tools.addView(button("Refresh",()->{Live.refreshNow(this,this::refreshed);updateStatus();}));
        category=new Spinner(this);tools.addView(category,new LinearLayout.LayoutParams(dp(155),dp(44)));
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!changingCategories)filter();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(4),dp(6),0,dp(4));root.addView(hero,new LinearLayout.LayoutParams(-1,dp(84)));
        detailLabel=text("ON NOW",11,0xFFFFA534);detailLabel.setTypeface(null,Typeface.BOLD);hero.addView(detailLabel);
        detailTitle=text("Choose A Channel",25,Color.WHITE);detailTitle.setTypeface(null,Typeface.BOLD);
        detailTitle.setSingleLine(true);detailTitle.setEllipsize(TextUtils.TruncateAt.END);hero.addView(detailTitle);
        detailText=text("Browse What's On Now And Next.",14,0xFFCCCCCC);detailText.setSingleLine(true);
        detailText.setEllipsize(TextUtils.TruncateAt.END);hero.addView(detailText);
        previewHint=text("Select A Channel To Start Watching",14,0xFFBEBEBE);previewHint.setGravity(Gravity.CENTER);
        root.addView(previewHint,new LinearLayout.LayoutParams(-1,0,1));
        status=text("Loading Channels…",11,0xFFB5B5B5);root.addView(status);
        guide=new ChannelGuideView(this);
        guide.setListener(new ChannelGuideView.Listener(){
            public void selected(int index,Live.Show programme){if(index<visible.size())showProgramme(visible.get(index),programme);}
            public void activate(int index,Live.Show programme){
                if(index>=visible.size())return;
                if(programme!=null&&programme.start>System.currentTimeMillis()){
                    new AlertDialog.Builder(LiveLibraryActivity.this).setTitle(Ui.displayTitle(programme.title))
                        .setMessage(visible.get(index).name+" · "+Ui.time(programme.start)+" – "+Ui.time(programme.stop)+"\n\nThis Programme Hasn't Started Yet.")
                        .setPositiveButton("Watch Channel Now",(d,w)->play(index)).setNegativeButton("Back To Guide",null).show();
                }else play(index);
            }
            public void favourite(int index){if(index<visible.size())toggleFavourite(visible.get(index));}
        });
        LinearLayout.LayoutParams gridParams=new LinearLayout.LayoutParams(-1,dp(188));gridParams.topMargin=dp(5);root.addView(guide,gridParams);
        TextView help=text("↑ ↓  Channels       ← →  Programme Times       OK  Watch       Hold OK / Menu  Favourite",11,0xFFB5B5B5);
        help.setPadding(0,dp(8),0,0);root.addView(help);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter();}
            public void afterTextChanged(Editable e){}
        });
        playbackInfo=text("",18,Color.WHITE);playbackInfo.setPadding(dp(20),dp(12),dp(20),dp(12));
        playbackInfo.setBackground(background(0xCE202020));playbackInfo.setMaxLines(3);playbackInfo.setVisibility(View.GONE);
        FrameLayout.LayoutParams infoParams=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        infoParams.bottomMargin=dp(30);infoParams.leftMargin=dp(42);infoParams.rightMargin=dp(42);stage.addView(playbackInfo,infoParams);
        video.setListener(new LiveVideoView.Listener(){
            public void state(String message,boolean failed){
                if(failed)getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                previewHint.setText(failed?"Channel Unavailable · Choose Another Channel":"");
                if(!guideShown){
                    if(playingChannel!=null&&message.equals(playingChannel.name))showPlaybackInfo();
                    else{handler.removeCallbacks(hideInfo);playbackInfo.setText(message);playbackInfo.setVisibility(View.VISIBLE);}
                }
            }
            public void audioLost(){playingChannel=null;previewHint.setText("Playback Stopped · Select A Channel");showGuide();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
        });
        setContentView(stage);root.requestFocus();
        Live.refresh(this,this::refreshed);
    }
    private void refreshed(){if(!isFinishing()&&!isDestroyed()){
        all=Live.channels(this);updateCategories();filter();updateStatus();
    }}
    private void updateCategories(){
        String previous=category.getSelectedItem()==null?"All Genres":category.getSelectedItem().toString();
        TreeSet<String> groups=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(Live.Channel ch:all)if(ch.group!=null&&!ch.group.isEmpty())groups.add(Ui.labelCase(ch.group));
        List<String> choices=new ArrayList<>();choices.add("All Genres");choices.addAll(groups);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        changingCategories=true;category.setAdapter(a);category.setSelection(Math.max(0,choices.indexOf(previous)));changingCategories=false;
    }
    private void filter(){
        String previous=selected==null?null:selected.url;
        String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String group=category.getSelectedItem()==null?"All Genres":category.getSelectedItem().toString();
        Set<String> fav=Live.favourites(this);visible.clear();
        for(Live.Channel ch:all){
            if(onlyFavourites&&!fav.contains(ch.url))continue;
            if(!group.equals("All Genres")&&!group.equals(Ui.labelCase(ch.group)))continue;
            if(!ch.name.toLowerCase(Locale.ROOT).contains(query))continue;
            visible.add(ch);
        }
        long now=System.currentTimeMillis();
        visible.sort((a,b)->{
            int hasGuide=Boolean.compare(b.now(now)!=null,a.now(now)!=null);
            return hasGuide!=0?hasGuide:a.name.compareToIgnoreCase(b.name);
        });
        if(!visible.isEmpty()){
            int index=0;for(int i=0;i<visible.size();i++)if(visible.get(i).url.equals(previous))index=i;
            guide.setChannels(visible,fav,index);
            if(firstFocus){firstFocus=false;guide.requestFocus();}
        }else{
            guide.setChannels(visible,fav,0);selected=null;detailLabel.setText("CHANNEL GUIDE");
            detailTitle.setText(Live.fetching()?"Loading Your Channels…":"No Channels To Show");
            detailText.setText(onlyFavourites?"Hold OK On A Channel To Add A Favourite.":"Try Another Search Or Genre. Open Channel Guide · US For Sources.");
        }
        updateStatus();
    }
    private void updateStatus(){
        if(status==null)return;
        status.setText((Live.fetching()?"Updating Channels And Guide… · ":Live.failed()?"Source Update Failed · ":"")
            +visible.size()+(visible.size()==1?" Channel":" Channels")+(all.isEmpty()?" · First Load May Take A Minute":""));
    }
    private void showProgramme(Live.Channel ch,Live.Show programme){
        selected=ch;long now=System.currentTimeMillis();
        boolean future=programme!=null&&programme.start>now;
        detailLabel.setText(future?"UP NEXT":"ON NOW");
        detailTitle.setText(Ui.displayTitle(programme==null?ch.name:programme.title));
        detailText.setText(Ui.displayTitle(ch.name)+"  ·  "+Ui.labelCase(ch.group)+(programme==null?"  ·  Programme Information Unavailable":
            "  ·  "+Ui.time(programme.start)+" – "+Ui.time(programme.stop)));
    }
    private void toggleFavourite(Live.Channel ch){
        boolean added=Live.toggleFavourite(this,ch);Toast.makeText(this,added?"Added To Favourites":"Removed From Favourites",Toast.LENGTH_SHORT).show();filter();
    }
    private void play(int index){
        if(index<0||index>=visible.size())return;
        playingChannel=visible.get(index);previewHint.setText("");
        showFullscreen();video.play(playingChannel);
    }
    private void showPlaybackInfo(){
        if(playingChannel==null)return;
        Live.Show now=playingChannel.now(System.currentTimeMillis());
        playbackInfo.setText(Ui.displayTitle(playingChannel.name)+(now==null?"":" · "+Ui.displayTitle(now.title))+"\nBack / OK: Channel Guide");
        playbackInfo.setVisibility(View.VISIBLE);handler.removeCallbacks(hideInfo);handler.postDelayed(hideInfo,5000);
    }
    private void showFullscreen(){
        guideShown=false;guideLayer.setVisibility(View.GONE);showPlaybackInfo();
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
    }
    private void showGuide(){
        guideShown=true;handler.removeCallbacks(hideInfo);playbackInfo.setVisibility(View.GONE);
        guideLayer.setVisibility(View.VISIBLE);guide.goToNow();guide.requestFocus();
    }
    @Override public void onBackPressed(){
        if(!guideShown){showGuide();return;}
        if(video.hasPlayback()){showFullscreen();return;}
        super.onBackPressed();
    }
    @Override public boolean onKeyDown(int key,KeyEvent event){
        if(!guideShown){
            if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_MENU){consumeGuideOpenUp=true;showGuide();return true;}
            if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){showPlaybackInfo();return true;}
            if((key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN)&&!visible.isEmpty()){
                int index=0;for(int i=0;i<visible.size();i++)if(playingChannel!=null&&visible.get(i).url.equals(playingChannel.url))index=i;
                play((index+(key==KeyEvent.KEYCODE_DPAD_UP?-1:1)+visible.size())%visible.size());return true;
            }
        }
        return super.onKeyDown(key,event);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(consumeGuideOpenUp&&event.getAction()==KeyEvent.ACTION_UP
                &&(event.getKeyCode()==KeyEvent.KEYCODE_DPAD_CENTER||event.getKeyCode()==KeyEvent.KEYCODE_ENTER||event.getKeyCode()==KeyEvent.KEYCODE_MENU)){
            consumeGuideOpenUp=false;return true;
        }
        return super.dispatchKeyEvent(event);
    }
    private void sources(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(24),dp(8),dp(24),dp(8));
        panel.addView(text("M3U Playlists · One Link Per Line",14,Color.WHITE));
        EditText playlists=new EditText(this);playlists.setText(String.join("\n",Prefs.playlists()));playlists.setMinLines(2);playlists.setTextSize(14);panel.addView(playlists);
        panel.addView(text("XMLTV Guides · Optional, One Link Per Line",14,Color.WHITE));
        EditText guides=new EditText(this);guides.setText(String.join("\n",Prefs.guides()));guides.setMinLines(2);guides.setTextSize(14);panel.addView(guides);
        panel.addView(text("Based On Idiot Box 1.0.0 · da-r-k / Free My TV · MIT Licence\nUS Channel List: iptv-org · Guide: iptv-epg.org",12,0xFFBEBEBE));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Channel Sources").setView(panel)
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null)
            .setNeutralButton("Restore US",(d,w)->{Prefs.setSources(Prefs.US_PLAYLIST,Prefs.US_GUIDE);Live.refreshNow(this,this::refreshed);updateStatus();}).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String p=playlists.getText().toString().trim(),g=guides.getText().toString().trim();
            if(p.isEmpty()||!validLinks(p)||!validLinks(g)){Toast.makeText(this,"Enter Complete http:// Or https:// Links, One Per Line.",Toast.LENGTH_LONG).show();return;}
            Prefs.setSources(p,g);dialog.dismiss();Live.refreshNow(this,this::refreshed);updateStatus();
        }));dialog.show();
    }
    private boolean validLinks(String text){
        for(String s:text.split("\n"))if(!s.trim().isEmpty())try{
            URI u=new URI(s.trim());if(u.getHost()==null||!("http".equalsIgnoreCase(u.getScheme())||"https".equalsIgnoreCase(u.getScheme())))return false;
        }catch(Exception e){return false;}return true;
    }
    @Override protected void onResume(){super.onResume();video.resume();handler.post(poll);}
    @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
    @Override protected void onStop(){video.stop();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);super.onStop();}
    @Override protected void onDestroy(){video.stop();handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
