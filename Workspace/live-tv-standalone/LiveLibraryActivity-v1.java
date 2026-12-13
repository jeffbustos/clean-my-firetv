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
    private ListView list;
    private BaseAdapter adapter;
    private TextView status,detailTitle,detailText;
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
        if(selected!=null) showDetails(selected);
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
        b.setOnClickListener(v->action.run());return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusableInTouchMode(true);
        root.setPadding(dp(42),dp(24),dp(42),dp(22));root.setBackgroundColor(0xFF0D1628);
        TextView title=text("Live TV",30,Color.WHITE);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        TextView subtitle=text("US channels · Select to watch · Hold OK or press Menu to favourite",13,0xFFADBBD1);
        root.addView(subtitle);
        LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(0,dp(12),0,dp(8));root.addView(tools);
        search=new EditText(this);search.setSingleLine(true);search.setHint("Search channels");search.setTextSize(15);
        search.setTextColor(Color.WHITE);search.setHintTextColor(0xFFADBBD1);
        tools.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));
        favourites=button("All channels",()->{onlyFavourites=!onlyFavourites;favourites.setText(onlyFavourites?"★ Favourites":"All channels");filter();});
        tools.addView(favourites);
        tools.addView(button("Refresh",()->{Live.refreshNow(this,this::refreshed);updateStatus();}));
        tools.addView(button("Sources",this::sources));
        category=new Spinner(this);tools.addView(category,new LinearLayout.LayoutParams(dp(150),dp(48)));
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!changingCategories)filter();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        status=text("Loading channels…",13,0xFF5DE1D4);root.addView(status);
        LinearLayout body=new LinearLayout(this);body.setPadding(0,dp(12),0,0);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        list=new ListView(this);list.setDivider(null);list.setPadding(dp(8),dp(8),dp(8),dp(8));
        list.setBackground(background(0xFF152238));list.setSelector(background(0xFF285967));
        list.setDrawSelectorOnTop(false);
        body.addView(list,new LinearLayout.LayoutParams(0,-1,1));
        ScrollView guideScroll=new ScrollView(this);guideScroll.setFocusable(false);
        LinearLayout guide=new LinearLayout(this);guide.setOrientation(LinearLayout.VERTICAL);
        guide.setPadding(dp(26),dp(12),0,0);guideScroll.addView(guide);
        body.addView(guideScroll,new LinearLayout.LayoutParams(0,-1,1));
        detailTitle=text("Choose a channel",25,Color.WHITE);detailTitle.setTypeface(null,Typeface.BOLD);guide.addView(detailTitle);
        detailText=text("The programme guide appears here when available.\n\nChannel availability varies by broadcaster and location.",16,0xFFBCC9DD);
        detailText.setPadding(0,dp(18),0,0);detailText.setLineSpacing(dp(5),1);guide.addView(detailText);
        adapter=new BaseAdapter(){
            public int getCount(){return visible.size();}
            public Object getItem(int position){return visible.get(position);}
            public long getItemId(int position){return position;}
            public View getView(int position,View recycled,android.view.ViewGroup parent){
                TextView row=recycled instanceof TextView?(TextView)recycled:text("",16,Color.WHITE);
                Live.Channel ch=visible.get(position);Live.Show now=ch.now(System.currentTimeMillis());
                String star=Live.favourites(LiveLibraryActivity.this).contains(ch.url)?"★ ":"";
                row.setText(star+ch.name+"\n"+(now==null?ch.group:now.title));
                row.setMaxLines(3);row.setEllipsize(TextUtils.TruncateAt.END);
                row.setPadding(dp(16),dp(12),dp(16),dp(12));row.setMinHeight(dp(70));return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(pos<visible.size())showDetails(visible.get(pos));}
            public void onNothingSelected(AdapterView<?> p){}
        });
        list.setOnItemClickListener((p,v,pos,id)->play(pos));
        list.setOnItemLongClickListener((p,v,pos,id)->{toggleFavourite(visible.get(pos));return true;});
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
        String previous=category.getSelectedItem()==null?"All categories":category.getSelectedItem().toString();
        TreeSet<String> groups=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(Live.Channel ch:all)if(ch.group!=null&&!ch.group.isEmpty())groups.add(ch.group);
        List<String> choices=new ArrayList<>();choices.add("All categories");choices.addAll(groups);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        changingCategories=true;category.setAdapter(a);category.setSelection(Math.max(0,choices.indexOf(previous)));changingCategories=false;
    }
    private void filter(){
        String previous=selected==null?null:selected.url;
        String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String group=category.getSelectedItem()==null?"All categories":category.getSelectedItem().toString();
        Set<String> fav=Live.favourites(this);visible.clear();
        for(Live.Channel ch:all){
            if(onlyFavourites&&!fav.contains(ch.url))continue;
            if(!group.equals("All categories")&&!group.equals(ch.group))continue;
            if(!ch.name.toLowerCase(Locale.ROOT).contains(query))continue;
            visible.add(ch);
        }
        adapter.notifyDataSetChanged();
        if(!visible.isEmpty()){
            int index=0;for(int i=0;i<visible.size();i++)if(visible.get(i).url.equals(previous))index=i;
            list.setSelection(index);showDetails(visible.get(index));
            if(firstFocus){firstFocus=false;list.requestFocus();}
        }else{selected=null;detailTitle.setText("No channels to show");detailText.setText(onlyFavourites?"Hold OK on a channel in All channels to add a favourite.":"Try another search or category. If the channel list is empty, check Sources and select Refresh.");}
        updateStatus();
    }
    private void updateStatus(){
        if(status==null)return;
        status.setText((Live.fetching()?"Updating channels and guide… · ":Live.failed()?"Source update failed · ":"")
            +visible.size()+" channels"+(all.isEmpty()?" · First load may take a minute":""));
    }
    private void showDetails(Live.Channel ch){
        selected=ch;detailTitle.setText(ch.name);
        long now=System.currentTimeMillis();StringBuilder out=new StringBuilder(ch.group+"\n\n");
        int count=0;
        for(Live.Show s:ch.shows)if(s.stop>now&&count++<7){
            out.append(s.start<=now?"NOW · ":Ui.time(s.start)+" · ").append(s.title).append("\n")
                .append(Ui.time(s.start)).append(" – ").append(Ui.time(s.stop)).append("\n\n");
        }
        if(count==0)out.append("Programme information is unavailable for this channel. You can still try watching it.\n\n");
        out.append("OK  Watch channel\nHold OK / Menu  Toggle favourite");detailText.setText(out);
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
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_MENU&&list.hasFocus()&&list.getSelectedItemPosition()>=0){toggleFavourite(visible.get(list.getSelectedItemPosition()));return true;}
        return super.onKeyDown(key,e);
    }
    @Override protected void onResume(){super.onResume();handler.post(poll);}
    @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
