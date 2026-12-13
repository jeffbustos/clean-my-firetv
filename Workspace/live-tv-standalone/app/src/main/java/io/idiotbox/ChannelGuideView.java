package io.idiotbox;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutorService;

/** A remote-driven guide: a fixed channel column and a shared, horizontally scrolling timeline. */
final class ChannelGuideView extends View {
    interface Listener {
        void selected(int index,Live.Show programme);
        void activate(int index,Live.Show programme);
        void favourite(int index);
        void topMenu();
    }
    private static final long HALF_HOUR=1800000L,HOUR=3600000L;
    private final float density;
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),image=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final TextPaint title=new TextPaint(Paint.ANTI_ALIAS_FLAG),small=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService images=Net.serial("guide-logos");
    private final LruCache<String,Bitmap> logos=new LruCache<>(24);
    private final Set<String> requested=new HashSet<>();
    private List<Live.Channel> channels=Collections.emptyList();
    private Set<String> favourites=Collections.emptySet();
    private Listener listener;
    private int row,firstRow;
    private long windowStart,cursorTime;
    private boolean held,closed,followNow=true;
    private float channelWidth,headerHeight,rowHeight,pixelsPerHour;

    ChannelGuideView(Context c){
        super(c);density=getResources().getDisplayMetrics().density;
        setFocusable(true);setFocusableInTouchMode(true);
        channelWidth=dp(188);headerHeight=dp(28);rowHeight=dp(40);pixelsPerHour=dp(234);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));title.setTextSize(dp(14));
        small.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));small.setTextSize(dp(12));
        goToNow();
    }
    private float dp(float n){return n*density;}
    void setListener(Listener l){listener=l;}
    void setChannels(List<Live.Channel> value,Set<String> fav,int index){
        channels=new ArrayList<>(value);favourites=new HashSet<>(fav);
        row=Math.max(0,Math.min(value.size()-1,index));ensureRowVisible();announce();invalidate();
    }
    void goToNow(){
        followNow=true;
        cursorTime=System.currentTimeMillis();windowStart=cursorTime/HALF_HOUR*HALF_HOUR;
        announce();invalidate();
    }
    void refreshClock(){
        if(followNow){cursorTime=System.currentTimeMillis();windowStart=cursorTime/HALF_HOUR*HALF_HOUR;announce();}
        invalidate();
    }
    int selectedIndex(){return channels.isEmpty()?-1:row;}
    boolean selectChannel(Live.Channel current){
        if(current==null)return false;
        int match=-1;
        for(int i=0;i<channels.size();i++){
            Live.Channel candidate=channels.get(i);
            if(candidate.url.equals(current.url)){match=i;break;}
            if(Prefs.channelKey(candidate).equals(Prefs.channelKey(current)))match=i;
        }
        if(match<0)return false;
        row=match;ensureRowVisible();announce();invalidate();return true;
    }
    Live.Show selectedShow(){return channels.isEmpty()?null:programme(channels.get(row),cursorTime);}
    private Live.Show programme(Live.Channel channel,long time){
        for(Live.Show s:channel.shows)if(s.start<=time&&s.stop>time)return s;return null;
    }
    private int visibleRows(){return Math.max(1,(int)((getHeight()-headerHeight)/rowHeight));}
    void stepChannel(int direction){
        if(channels.isEmpty())return;
        row=Math.max(0,Math.min(channels.size()-1,row+direction));
        ensureRowVisible();announce();invalidate();
    }
    private void ensureRowVisible(){
        if(row<firstRow)firstRow=row;
        if(row>=firstRow+visibleRows())firstRow=row-visibleRows()+1;
        firstRow=Math.max(0,Math.min(firstRow,Math.max(0,channels.size()-visibleRows())));
    }
    private float x(long time){return channelWidth+(time-windowStart)/(float)HOUR*pixelsPerHour;}
    private long timeAt(float x){return windowStart+(long)((x-channelWidth)/pixelsPerHour*HOUR);}
    private long end(){return timeAt(getWidth());}
    private void announce(){
        if(listener==null||channels.isEmpty())return;
        Live.Channel ch=channels.get(row);Live.Show show=selectedShow();
        setContentDescription(ch.name+", "+(show==null?"No Programme Information":show.title+", "+Ui.time(show.start)));
        listener.selected(row,show);
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){ensureRowVisible();}
    @Override protected void onFocusChanged(boolean gain,int direction,android.graphics.Rect old){super.onFocusChanged(gain,direction,old);invalidate();}
    private void rounded(Canvas c,float l,float t,float r,float b,int color){
        fill.setColor(color);fill.setStyle(Paint.Style.FILL);box.set(l,t,r,b);c.drawRoundRect(box,dp(4),dp(4),fill);
    }
    private void line(Canvas c,String text,float left,float baseline,float width,TextPaint paint,int color){
        if(width<=0)return;paint.setColor(color);
        c.drawText(TextUtils.ellipsize(text==null?"":text,paint,width,TextUtils.TruncateAt.END).toString(),left,baseline,paint);
    }
    private void twoLines(Canvas c,String text,float left,float top,float width,int color){
        if(width<=dp(12))return;
        text=Ui.displayTitle(text);
        Paint.FontMetrics metrics=title.getFontMetrics();
        float height=rowHeight-dp(4),lineHeight=metrics.descent-metrics.ascent;
        int chars=title.breakText(text,true,width,null);
        if(chars>=text.length()){
            line(c,text,left,top+(height-metrics.ascent-metrics.descent)/2,width,title,color);return;
        }
        int space=text.lastIndexOf(' ',chars);if(space>0)chars=space;
        float baseline=top+(height-2*lineHeight-dp(1))/2-metrics.ascent;
        line(c,text.substring(0,chars),left,baseline,width,title,color);
        line(c,text.substring(chars).trim(),left,baseline+lineHeight+dp(1),width,title,color);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        long now=System.currentTimeMillis();
        float headerBaseline=(headerHeight-small.ascent()-small.descent())/2;
        line(canvas,"Channels",dp(14),headerBaseline,channelWidth-dp(20),small,0xFFD0D0D0);
        canvas.save();canvas.clipRect(channelWidth,0,getWidth(),getHeight());
        for(long tick=windowStart;tick<end()+HALF_HOUR;tick+=HALF_HOUR){
            float at=x(tick);fill.setColor(0x603F3F3F);canvas.drawRect(at,headerHeight,at+dp(1),getHeight(),fill);
            line(canvas,Ui.time(tick),at+dp(8),headerBaseline,pixelsPerHour/2-dp(12),small,0xFFD0D0D0);
        }
        canvas.restore();
        if(channels.isEmpty()){
            line(canvas,Live.fetching()?"Loading Channels And Programme Guide…":"No Channels Match Your Filters",dp(20),headerHeight+dp(50),getWidth()-dp(40),title,Color.WHITE);return;
        }
        for(int index=firstRow;index<Math.min(channels.size(),firstRow+visibleRows());index++){
            Live.Channel ch=channels.get(index);float top=headerHeight+(index-firstRow)*rowHeight;
            rounded(canvas,0,top,channelWidth-dp(5),top+rowHeight-dp(4),index==row?0xF23B3B3B:0xE6252525);
            Bitmap logo=logo(ch.logo);
            if(logo!=null){
                float scale=Math.min(dp(44)/logo.getWidth(),dp(34)/logo.getHeight());
                float w=logo.getWidth()*scale,h=logo.getHeight()*scale;
                box.set(dp(10)+(dp(44)-w)/2,top+(rowHeight-dp(4)-h)/2,dp(10)+(dp(44)+w)/2,top+(rowHeight-dp(4)+h)/2);
                canvas.drawBitmap(logo,null,box,image);
            }else{
                String number=String.format(Locale.US,"%03d",index+1);small.setColor(0xFFBDBDBD);
                canvas.drawText(number,dp(10)+(dp(44)-small.measureText(number))/2,top+(rowHeight-dp(4)-small.ascent()-small.descent())/2,small);
            }
            String name=(favourites.contains(ch.url)?"★ ":"")+ch.name;
            twoLines(canvas,name,dp(65),top,channelWidth-dp(75),Color.WHITE);
            canvas.save();canvas.clipRect(channelWidth,top,getWidth(),top+rowHeight);
            long cursor=windowStart;
            for(Live.Show show:ch.shows){
                if(show.stop<=windowStart||show.start>=end()||show.stop<=show.start)continue;
                long begin=Math.max(cursor,show.start);
                if(begin>cursor)cell(canvas,index,null,cursor,begin,top);
                if(show.stop>begin){cell(canvas,index,show,begin,Math.min(show.stop,end()),top);cursor=Math.min(show.stop,end());}
            }
            if(cursor<end())cell(canvas,index,null,cursor,end(),top);
            canvas.restore();
        }
        if(now>=windowStart&&now<end()){
            fill.setColor(0xFFFFA534);float live=x(now);
            canvas.drawRect(live,headerHeight,live+dp(1.5f),headerHeight+visibleRows()*rowHeight,fill);
            Path triangle=new Path();triangle.moveTo(live-dp(5),headerHeight-dp(6));triangle.lineTo(live+dp(6),headerHeight-dp(6));triangle.lineTo(live,headerHeight+dp(1));triangle.close();canvas.drawPath(triangle,fill);
        }
    }
    private void cell(Canvas c,int index,Live.Show show,long begin,long stop,float top){
        boolean selected=index==row&&cursorTime>=begin&&cursorTime<stop;
        float left=Math.max(channelWidth,x(begin))+dp(2),right=x(stop)-dp(2);
        int color=selected?(hasFocus()?0xFFFFA534:0xF2555555):0xE6303030;
        rounded(c,left,top,right,top+rowHeight-dp(4),color);
        int textColor=selected&&hasFocus()?0xFF181818:show==null?0xFFBDBDBD:Color.WHITE;
        twoLines(c,show==null?"No Programme Information":show.title,left+dp(10),top,right-left-dp(20),textColor);
    }
    private Bitmap logo(String url){
        if(url==null||url.isEmpty()||closed)return null;
        Bitmap value=logos.get(url);if(value!=null||requested.contains(url))return value;
        requested.add(url);
        images.execute(()->{
            File f=Live.store(getContext().getApplicationContext(),url);Bitmap bitmap=null;
            if(f!=null){
                BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),bounds);
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=Math.max(1,Math.max(bounds.outWidth/160,bounds.outHeight/100));
                bitmap=BitmapFactory.decodeFile(f.getPath(),opts);
            }
            Bitmap answer=bitmap;main.post(()->{if(!closed&&answer!=null){requested.remove(url);logos.put(url,answer);invalidate();}});
        });return null;
    }
    @Override public boolean onKeyDown(int key,KeyEvent event){
        if(channels.isEmpty()&&key==KeyEvent.KEYCODE_DPAD_UP){if(listener!=null)listener.topMenu();return true;}
        if(channels.isEmpty())return super.onKeyDown(key,event);
        switch(key){
            case KeyEvent.KEYCODE_DPAD_UP:
                if(row==firstRow){if(event.getRepeatCount()==0&&listener!=null)listener.topMenu();return true;}
                row--;break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if(row<Math.min(channels.size(),firstRow+visibleRows())-1)row++;
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                followNow=false;
                Live.Show show=selectedShow();
                long next=key==KeyEvent.KEYCODE_DPAD_RIGHT?(show==null?cursorTime+HALF_HOUR:show.stop+1):(show==null?cursorTime-HALF_HOUR:show.start-1);
                long earliest=System.currentTimeMillis()/HALF_HOUR*HALF_HOUR;
                cursorTime=Math.max(earliest,Math.min(System.currentTimeMillis()+24*HOUR,next));
                if(cursorTime<windowStart)windowStart=cursorTime/HALF_HOUR*HALF_HOUR;
                if(cursorTime>=end()-HALF_HOUR)windowStart=(cursorTime-HALF_HOUR)/HALF_HOUR*HALF_HOUR;
                break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:if(event.getRepeatCount()==0){held=false;event.startTracking();}return true;
            default:return super.onKeyDown(key,event);
        }
        ensureRowVisible();announce();invalidate();return true;
    }
    @Override public boolean onKeyLongPress(int key,KeyEvent event){
        if((key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)&&!channels.isEmpty()){
            held=true;if(listener!=null)listener.favourite(row);return true;
        }return super.onKeyLongPress(key,event);
    }
    @Override public boolean onKeyUp(int key,KeyEvent event){
        if((key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)&&!channels.isEmpty()){
            if(!held&&!event.isCanceled()&&listener!=null)listener.activate(row,selectedShow());return true;
        }return super.onKeyUp(key,event);
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        if(e.getAction()==android.view.MotionEvent.ACTION_DOWN)return true;
        if(e.getAction()==android.view.MotionEvent.ACTION_UP){
            int hit=firstRow+(int)((e.getY()-headerHeight)/rowHeight);
            if(e.getY()>=headerHeight&&hit>=0&&hit<channels.size()){
                row=hit;followNow=e.getX()<channelWidth;cursorTime=followNow?System.currentTimeMillis():timeAt(e.getX());requestFocus();announce();invalidate();
                performClick();if(listener!=null)listener.activate(row,selectedShow());
            }return true;
        }return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override protected void onDetachedFromWindow(){closed=true;images.shutdownNow();main.removeCallbacksAndMessages(null);logos.evictAll();super.onDetachedFromWindow();}
}
