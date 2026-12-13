package io.idiotbox;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

final class Prefs {
    static final String US_PLAYLIST="https://iptv-org.github.io/iptv/countries/us.m3u";
    static final String US_GUIDE="https://iptv-epg.org/files/epg-us.xml";
    private static Context app;
    static void init(Context c) { app=c.getApplicationContext(); }
    static SharedPreferences sp() { return app.getSharedPreferences("sources",0); }
    static List<String> playlists() { return lines(sp().getString("playlists",US_PLAYLIST)); }
    static List<String> guides() { return lines(sp().getString("guides",US_GUIDE)); }
    static boolean ownPlaylists() { return true; }
    static boolean ownGuides() { return true; }
    static void setSources(String playlists,String guides) {
        sp().edit().putString("playlists",playlists).putString("guides",guides).apply();
    }
    static Set<String> unavailable(){return new HashSet<>(sp().getStringSet("unavailable",Collections.emptySet()));}
    static long refreshEpoch(){return sp().getLong("refresh_epoch",0);}
    static String channelKey(Live.Channel channel){return channel.name.trim().toLowerCase(Locale.ROOT);}
    static String lastPlayedChannel(){return sp().getString("last_played_channel",null);}
    static void rememberPlayback(Live.Channel channel){
        String key=channelKey(channel);
        if(!key.equals(lastPlayedChannel()))sp().edit().putString("last_played_channel",key).apply();
    }
    static void hideUnavailable(Live.Channel channel){
        Set<String> hidden=unavailable();hidden.add(channelKey(channel));sp().edit().putStringSet("unavailable",hidden).apply();
    }
    static void restoreUnavailable(){
        sp().edit().remove("unavailable").putLong("refresh_epoch",refreshEpoch()+1).apply();
    }
    private static List<String> lines(String value) {
        List<String> out=new ArrayList<>();
        for(String s:value.split("\\n")) if(!s.trim().isEmpty()) out.add(s.trim());
        return out;
    }
}
