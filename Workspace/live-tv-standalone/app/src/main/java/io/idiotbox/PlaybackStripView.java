package io.idiotbox;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.View;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** The original channel information strip, shared by loading and playing states. */
final class PlaybackStripView extends View {
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),image=new Paint(Paint.FILTER_BITMAP_FLAG);
    private TextPaint title,label,meta,dim;
    private final RectF box=new RectF();
    private LinearGradient shade;
    private float scale;
    private Live.Channel channel;
    private boolean loading;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService images=Net.serial("strip-logos");
    private final LruCache<String,Bitmap> logos=new LruCache<>(8);
    private final Set<String> pending=new HashSet<>();
    private boolean closed;
    private final Runnable tick=()->invalidate();

    PlaybackStripView(Context context){super(context);setFocusable(false);}
    void setChannel(Live.Channel ch,boolean buffering){channel=ch;loading=buffering;invalidate();}
    void setLoading(boolean value){loading=value;invalidate();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        scale=w/1920f;
        title=new TextPaint(Ui.text(Ui.semibold,50*scale,Color.WHITE));
        label=new TextPaint(Ui.text(Ui.semibold,20*scale,0xFFE5E5E5));
        meta=new TextPaint(Ui.text(Ui.medium,22*scale,0xFFE0E0E0));
        dim=new TextPaint(Ui.text(Ui.medium,19*scale,0xFFBABABA));
        shade=new LinearGradient(0,h-390*scale,0,h,new int[]{0x00181818,0xF2181818},null,Shader.TileMode.CLAMP);
    }
    private void line(Canvas c,String value,float left,float baseline,float width,TextPaint paint){
        c.drawText(TextUtils.ellipsize(value,paint,Math.max(1,width),TextUtils.TruncateAt.END).toString(),left,baseline,paint);
    }
    @Override protected void onDraw(Canvas canvas){
        if(channel==null||title==null)return;
        float w=getWidth(),h=getHeight(),left=96*scale,bottom=h-66*scale;
        fill.setShader(shade);canvas.drawRect(0,h-390*scale,w,h,fill);fill.setShader(null);
        box.set(left,bottom-100*scale,left+150*scale,bottom);
        fill.setColor(0xCC303030);canvas.drawRoundRect(box,14*scale,14*scale,fill);
        Bitmap logo=logo(channel.logo);
        if(logo!=null){
            float s=Math.min(126*scale/logo.getWidth(),76*scale/logo.getHeight());
            float bw=logo.getWidth()*s,bh=logo.getHeight()*s,cx=box.centerX(),cy=box.centerY();
            box.set(cx-bw/2,cy-bh/2,cx+bw/2,cy+bh/2);canvas.drawBitmap(logo,null,box,image);
        }
        float x=left+182*scale;
        box.set(x,bottom-135*scale,x+60*scale,bottom-109*scale);
        fill.setColor(0xFFFFA534);canvas.drawRoundRect(box,5*scale,5*scale,fill);
        label.setColor(0xFF181818);canvas.drawText("LIVE",x+8*scale,bottom-115*scale,label);label.setColor(0xFFE5E5E5);
        line(canvas,Ui.displayTitle(channel.name),x+76*scale,bottom-115*scale,w-x-490*scale,label);
        long now=System.currentTimeMillis();Live.Show show=channel.now(now),next=channel.next(now);
        line(canvas,Ui.displayTitle(show==null?channel.name:show.title),x,bottom-53*scale,w-x-105*scale,title);
        if(show!=null){
            String start=Ui.time(show.start),end=Ui.time(show.stop);
            canvas.drawText(start,x,bottom-13*scale,meta);
            float from=x+meta.measureText(start)+20*scale;
            float width=Math.min(630*scale,w-from-meta.measureText(end)-145*scale);
            box.set(from,bottom-27*scale,from+width,bottom-20*scale);fill.setColor(0xFF666666);canvas.drawRoundRect(box,3*scale,3*scale,fill);
            box.right=from+width*Ui.clamp((now-show.start)/(float)Math.max(1,show.stop-show.start));
            fill.setColor(0xFFFFA534);canvas.drawRoundRect(box,3*scale,3*scale,fill);
            canvas.drawText(end,from+width+20*scale,bottom-13*scale,meta);
        }else line(canvas,Ui.labelCase(channel.group),x,bottom-13*scale,w-x-100*scale,meta);
        if(next!=null)line(canvas,"Next · "+Ui.displayTitle(next.title),x,bottom+20*scale,w-x-430*scale,dim);
        String hint=loading?"Loading…":"Back / OK: Channel Guide";
        dim.setColor(loading?0xFFFFA534:0xFFBABABA);
        canvas.drawText(hint,w-96*scale-dim.measureText(hint),bottom+20*scale,dim);
        removeCallbacks(tick);if(getVisibility()==VISIBLE)postDelayed(tick,1000);
    }
    private Bitmap logo(String url){
        if(url==null||url.isEmpty()||closed)return null;
        Bitmap cached=logos.get(url);if(cached!=null||pending.contains(url))return cached;
        pending.add(url);images.execute(()->{
            Bitmap value=null;
            try{
                File f=Live.store(getContext().getApplicationContext(),url);
                if(f!=null){
                    BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),bounds);
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=Math.max(1,Math.max(bounds.outWidth/250,bounds.outHeight/160));
                    value=BitmapFactory.decodeFile(f.getPath(),opts);
                }
            }catch(RuntimeException ignored){}
            Bitmap ready=value;main.post(()->{if(!closed&&ready!=null){pending.remove(url);logos.put(url,ready);invalidate();}});
        });return null;
    }
    @Override protected void onDetachedFromWindow(){closed=true;images.shutdownNow();main.removeCallbacksAndMessages(null);removeCallbacks(tick);logos.evictAll();super.onDetachedFromWindow();}
}
