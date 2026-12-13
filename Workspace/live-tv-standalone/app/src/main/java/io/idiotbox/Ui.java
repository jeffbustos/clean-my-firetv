package io.idiotbox;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import java.util.Locale;

final class Ui {
    private static final java.util.regex.Pattern WORDS=java.util.regex.Pattern.compile("[\\p{L}\\p{N}]+");
    private static final java.util.Set<String> ACRONYMS=new java.util.HashSet<>(java.util.Arrays.asList("TV","US","USA","UK","HD","UHD","FHD","4K","LGBTQ","DJ"));
    static final Typeface semibold=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static final Typeface medium=Typeface.create("sans-serif",Typeface.NORMAL);
    static void init(Context c) {}
    static Paint text(Typeface font,float size,int color) {
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setTypeface(font);p.setTextSize(size);p.setColor(color);return p;
    }
    static Locale locale(){return Locale.getDefault();}
    static String tr(String s){return s;}
    static String trf(String s,String key,String value){return s.replace("{"+key+"}",value);}
    static String time(long t){return java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new java.util.Date(t));}
    static float clamp(float f){return Math.max(0,Math.min(1,f));}
    static float halfCap(Paint p){return -(p.ascent()+p.descent())/2;}
    static String labelCase(String value){
        if(value==null)return "";
        java.util.regex.Matcher words=WORDS.matcher(value);
        StringBuffer out=new StringBuffer();
        while(words.find()){
            String word=words.group(),upper=word.toUpperCase(Locale.ROOT);
            String formatted=ACRONYMS.contains(upper)?upper:word.substring(0,1).toUpperCase(Locale.ROOT)+word.substring(1).toLowerCase(Locale.ROOT);
            words.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(formatted));
        }
        words.appendTail(out);return out.toString();
    }
    /** Capitalize lower-case words while retaining provider spelling for brands and acronyms. */
    static String displayTitle(String value){
        if(value==null)return "";
        java.util.regex.Matcher words=WORDS.matcher(value);StringBuffer out=new StringBuffer();
        while(words.find()){
            String word=words.group(),upper=word.toUpperCase(Locale.ROOT);
            boolean branded=!word.equals(word.toLowerCase(Locale.ROOT));
            String formatted=ACRONYMS.contains(upper)?upper:branded?word:word.substring(0,1).toUpperCase(Locale.ROOT)+word.substring(1);
            words.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(formatted));
        }
        words.appendTail(out);return out.toString();
    }
}
