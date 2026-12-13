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
        backgrounds.addState(new int[]{},background(0xFF253244));b.setBackground(backgrounds);
        b.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{0xFF101722,Color.WHITE}));
        b.setPadding(dp(12),0,dp(12),0);b.setMinimumWidth(0);b.setMinWidth(0);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(36));params.setMargins(dp(4),0,dp(4),0);b.setLayoutParams(params);
        b.setOnClickListener(v->action.run());return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusableInTouchMode(true);
        root.setPadding(dp(42),dp(24),dp(42),dp(22));root.setBackgroundColor(0xFF0D1628);
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Live TV",26,Color.WHITE);title.setTypeface(null,Typeface.BOLD);
        heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView label=text("CHANNEL GUIDE  ·  US",12,0xFFADBBD1);heading.addView(label);root.addView(heading);
        LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(0,dp(6),0,0);root.addView(tools);
        search=new EditText(this);search.setSingleLine(true);search.setHint("Search channels");search.setTextSize(14);
        search.setTextColor(Color.WHITE);search.setHintTextColor(0xFFADBBD1);
        tools.addView(search,new LinearLayout.LayoutParams(0,dp(44),1));
        favourites=button("All channels",()->{onlyFavourites=!onlyFavourites;favourites.setText(onlyFavourites?"★ Favourites":"All channels");filter();});
        tools.addView(favourites);
        tools.addView(button("Now",()->{guide.goToNow();guide.requestFocus();}));
        tools.addView(button("Refresh",()->{Live.refreshNow(this,this::refreshed);updateStatus();}));
        tools.addView(button("Sources",this::sources));
        category=new Spinner(this);tools.addView(category,new LinearLayout.LayoutParams(dp(155),dp(44)));
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!changingCategories)filter();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(4),dp(9),0,dp(8));root.addView(hero,new LinearLayout.LayoutParams(-1,dp(101)));
        detailLabel=text("ON NOW",11,0xFFFFA534);detailLabel.setTypeface(null,Typeface.BOLD);hero.addView(detailLabel);
        detailTitle=text("Choose a channel",25,Color.WHITE);detailTitle.setTypeface(null,Typeface.BOLD);
        detailTitle.setSingleLine(true);detailTitle.setEllipsize(TextUtils.TruncateAt.END);hero.addView(detailTitle);
        detailText=text("Browse what's on now and next.",14,0xFFBCC9DD);detailText.setSingleLine(true);
        detailText.setEllipsize(TextUtils.TruncateAt.END);hero.addView(detailText);
        status=text("Loading channels…",11,0xFF9AAEC5);root.addView(status);
        guide=new ChannelGuideView(this);
        guide.setListener(new ChannelGuideView.Listener(){
            public void selected(int index,Live.Show programme){if(index<visible.size())showProgramme(visible.get(index),programme);}
            public void activate(int index,Live.Show programme){
                if(index>=visible.size())return;
                if(programme!=null&&programme.start>System.currentTimeMillis()){
                    new AlertDialog.Builder(LiveLibraryActivity.this).setTitle(programme.title)
                        .setMessage(visible.get(index).name+" · "+Ui.time(programme.start)+" – "+Ui.time(programme.stop)+"\n\nThis programme hasn't started yet.")
                        .setPositiveButton("Watch channel now",(d,w)->play(index)).setNegativeButton("Back to guide",null).show();
                }else play(index);
            }
            public void favourite(int index){if(index<visible.size())toggleFavourite(visible.get(index));}
        });
        LinearLayout.LayoutParams gridParams=new LinearLayout.LayoutParams(-1,0,1);gridParams.topMargin=dp(5);root.addView(guide,gridParams);
        TextView help=text("↑ ↓  Channels       ← →  Programme times       OK  Watch       Hold OK / Menu  Favourite",11,0xFF9AAEC5);
        help.setPadding(0,dp(8),0,0);root.addView(help);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter();}
            public void afterTextChanged(Editable e){}
        });
        setContentView(root);root.requestFocus();
        Live.refresh(this,this::refreshed);
    }
    private void refreshed(){if(!isFinishing()&&!isDestroyed()){
        all=Live.channels(this);updateCategories();filter();updateStatus();
    }}
    private void updateCategories(){
        String previous=category.getSelectedItem()==null?"All genres":category.getSelectedItem().toString();
        TreeSet<String> groups=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(Live.Channel ch:all)if(ch.group!=null&&!ch.group.isEmpty())groups.add(ch.group);
        List<String> choices=new ArrayList<>();choices.add("All genres");choices.addAll(groups);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        changingCategories=true;category.setAdapter(a);category.setSelection(Math.max(0,choices.indexOf(previous)));changingCategories=false;
    }
    private void filter(){
        String previous=selected==null?null:selected.url;
        String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String group=category.getSelectedItem()==null?"All genres":category.getSelectedItem().toString();
        Set<String> fav=Live.favourites(this);visible.clear();
        for(Live.Channel ch:all){
            if(onlyFavourites&&!fav.contains(ch.url))continue;
            if(!group.equals("All genres")&&!group.equals(ch.group))continue;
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
            detailTitle.setText(Live.fetching()?"Loading your channels…":"No channels to show");
            detailText.setText(onlyFavourites?"Hold OK on a channel to add a favourite.":"Try another search or category, or check Sources.");
        }
        updateStatus();
    }
    private void updateStatus(){
        if(status==null)return;
        status.setText((Live.fetching()?"Updating channels and guide… · ":Live.failed()?"Source update failed · ":"")
            +visible.size()+(visible.size()==1?" channel":" channels")+(all.isEmpty()?" · First load may take a minute":""));
    }
    private void showProgramme(Live.Channel ch,Live.Show programme){
        selected=ch;long now=System.currentTimeMillis();
        boolean future=programme!=null&&programme.start>now;
        detailLabel.setText(future?"UP NEXT":"ON NOW");
        detailTitle.setText(programme==null?ch.name:programme.title);
        detailText.setText(ch.name+"  ·  "+ch.group+(programme==null?"  ·  Programme information unavailable":
            "  ·  "+Ui.time(programme.start)+" – "+Ui.time(programme.stop)));
    }
    private void toggleFavourite(Live.Channel ch){
        boolean added=Live.toggleFavourite(this,ch);Toast.makeText(this,added?"Added to favourites":"Removed from favourites",Toast.LENGTH_SHORT).show();filter();
    }
    private void play(int index){
        ArrayList<String> urls=new ArrayList<>();for(Live.Channel ch:visible)urls.add(ch.url);
        startActivity(new Intent(this,LivePlayerActivity.class).putStringArrayListExtra(LivePlayerActivity.EXTRA_URLS,urls).putExtra(LivePlayerActivity.EXTRA_INDEX,index));
    }
    private void sources(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(24),dp(8),dp(24),dp(8));
        panel.addView(text("M3U playlists · one link per line",14,Color.WHITE));
        EditText playlists=new EditText(this);playlists.setText(String.join("\n",Prefs.playlists()));playlists.setMinLines(2);playlists.setTextSize(14);panel.addView(playlists);
        panel.addView(text("XMLTV guides · optional, one link per line",14,Color.WHITE));
        EditText guides=new EditText(this);guides.setText(String.join("\n",Prefs.guides()));guides.setMinLines(2);guides.setTextSize(14);panel.addView(guides);
        panel.addView(text("Based on Idiot Box 1.0.0 · da-r-k / Free My TV · MIT licence\nUS channel list: iptv-org · Guide: iptv-epg.org",12,0xFFADBBD1));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Channel sources").setView(panel)
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null)
            .setNeutralButton("Restore US",(d,w)->{Prefs.setSources(Prefs.US_PLAYLIST,Prefs.US_GUIDE);Live.refreshNow(this,this::refreshed);updateStatus();}).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String p=playlists.getText().toString().trim(),g=guides.getText().toString().trim();
            if(p.isEmpty()||!validLinks(p)||!validLinks(g)){Toast.makeText(this,"Enter complete http:// or https:// links, one per line.",Toast.LENGTH_LONG).show();return;}
            Prefs.setSources(p,g);dialog.dismiss();Live.refreshNow(this,this::refreshed);updateStatus();
        }));dialog.show();
    }
    private boolean validLinks(String text){
        for(String s:text.split("\n"))if(!s.trim().isEmpty())try{
            URI u=new URI(s.trim());if(u.getHost()==null||!("http".equalsIgnoreCase(u.getScheme())||"https".equalsIgnoreCase(u.getScheme())))return false;
        }catch(Exception e){return false;}return true;
    }
    @Override protected void onResume(){super.onResume();handler.post(poll);}
    @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
