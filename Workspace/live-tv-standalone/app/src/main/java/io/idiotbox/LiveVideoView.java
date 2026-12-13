package io.idiotbox;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.*;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
import android.view.TextureView;

/** One player and one surface shared by fullscreen playback and the guide overlay. */
final class LiveVideoView extends TextureView implements TextureView.SurfaceTextureListener {
    interface Listener {
        void state(String message,boolean failed);
        void playbackStarted(Live.Channel channel);
        void audioLost();
        void unavailable(Live.Channel channel);
    }
    private final Handler main=new Handler(Looper.getMainLooper());
    private final AudioManager audio;
    private AudioFocusRequest focus;
    private MediaPlayer player;
    private Surface surface;
    private Live.Channel channel;
    private Listener listener;
    private boolean active,resumeAfterFocusLoss,prepared,failed;
    private int videoWidth,videoHeight;
    private int retries;
    private long requestId;
    private Runnable startupTimeout,retryTask;

    LiveVideoView(Context context){
        super(context);audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
        setSurfaceTextureListener(this);setFocusable(false);
    }
    void setListener(Listener value){listener=value;}
    boolean hasPlayback(){return channel!=null&&player!=null&&!failed;}
    void play(Live.Channel value){
        if(channel!=null&&channel.url.equals(value.url)&&player!=null&&!failed){report(prepared?channel.name:"Loading "+channel.name+"…",false);return;}
        cancelPending();requestId++;retries=0;channel=value;active=true;start();
    }
    void resume(){active=true;if(channel!=null&&player==null)start();}
    void stop(){active=false;requestId++;cancelPending();release();}
    private void cancelPending(){
        if(startupTimeout!=null)main.removeCallbacks(startupTimeout);
        if(retryTask!=null)main.removeCallbacks(retryTask);
        startupTimeout=retryTask=null;
    }
    private void streamFailed(Live.Channel requested){
        release();if(!active||channel!=requested)return;
        if(retries++==0){
            final long token=requestId;
            retryTask=()->{retryTask=null;if(active&&requestId==token&&channel==requested)start();};
            main.postDelayed(retryTask,800);
        }else{
            cancelPending();channel=null;failed=true;
            if(listener!=null)listener.unavailable(requested);
        }
    }
    private void report(String value,boolean error){failed=error;if(listener!=null)listener.state(value,error);}
    private void start(){
        release();if(!active||channel==null||surface==null)return;
        final Live.Channel requested=channel;
        report("Loading "+requested.name+"…",false);
        try{
            AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build();
            focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes)
                    .setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(change->{
                        if(player==null)return;
                        try{
                            if(change==AudioManager.AUDIOFOCUS_GAIN){
                                if(resumeAfterFocusLoss&&prepared)player.start();resumeAfterFocusLoss=false;
                            }else if(change==AudioManager.AUDIOFOCUS_LOSS){
                                requestId++;cancelPending();channel=null;release();if(listener!=null)listener.audioLost();
                            }else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK){
                                resumeAfterFocusLoss=prepared&&player.isPlaying();if(resumeAfterFocusLoss)player.pause();
                            }
                        }catch(IllegalStateException ignored){}
                    },main).build();
            if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
                release();report("Audio Is In Use By Another App",true);return;
            }
            MediaPlayer media=new MediaPlayer();player=media;
            media.setAudioAttributes(attributes);media.setSurface(surface);
            media.setOnVideoSizeChangedListener((mp,w,h)->{if(mp==player){videoWidth=w;videoHeight=h;fit();}});
            media.setOnPreparedListener(mp->{if(mp==player&&active){prepared=true;mp.start();}});
            media.setOnInfoListener((mp,what,extra)->{
                if(mp==player&&what==MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START){
                    if(startupTimeout!=null)main.removeCallbacks(startupTimeout);startupTimeout=null;retries=0;
                    AppLog.w("live: video started for "+requested.name+" [shared guide player]");
                    if(listener!=null)listener.playbackStarted(requested);
                    report(requested.name,false);
                }return false;
            });
            media.setOnErrorListener((mp,what,extra)->{
                if(mp!=player)return true;
                AppLog.w("live: "+requested.name+" didn't play ("+what+"/"+extra+")");
                streamFailed(requested);return true;
            });
            media.setOnCompletionListener(mp->{if(mp==player)streamFailed(requested);});
            media.setDataSource(getContext(),Uri.parse(requested.url));media.prepareAsync();
            final long token=requestId;
            startupTimeout=()->{if(player==media&&requestId==token)streamFailed(requested);};
            main.postDelayed(startupTimeout,18000);
        }catch(Exception error){
            AppLog.w("live: "+requested.name+": "+error.getMessage());
            streamFailed(requested);
        }
    }
    private void release(){
        if(startupTimeout!=null)main.removeCallbacks(startupTimeout);startupTimeout=null;
        prepared=false;resumeAfterFocusLoss=false;
        MediaPlayer old=player;player=null;
        if(old!=null)try{old.release();}catch(RuntimeException ignored){}
        AudioFocusRequest oldFocus=focus;focus=null;if(oldFocus!=null)audio.abandonAudioFocusRequest(oldFocus);
    }
    private void fit(){
        if(videoWidth<=0||videoHeight<=0||getWidth()==0||getHeight()==0)return;
        float aspect=videoWidth/(float)videoHeight,screen=getWidth()/(float)getHeight();
        Matrix transform=new Matrix();
        transform.setScale(aspect<screen?aspect/screen:1,aspect>screen?screen/aspect:1,getWidth()/2f,getHeight()/2f);
        setTransform(transform);
    }
    @Override public void onSurfaceTextureAvailable(SurfaceTexture texture,int width,int height){surface=new Surface(texture);if(active&&channel!=null)start();}
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture texture,int width,int height){fit();}
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture texture){requestId++;cancelPending();release();if(surface!=null)surface.release();surface=null;return true;}
    @Override public void onSurfaceTextureUpdated(SurfaceTexture texture){}
}
