package io.idiotbox;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Keeps white guide text readable while leaving an open view of the live picture. */
final class GuideShadeView extends View {
    private final Paint paint=new Paint();
    GuideShadeView(Context context){super(context);setFocusable(false);}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        paint.setShader(new LinearGradient(0,0,0,h,
            new int[]{0xEB181818,0x8A181818,0x18181818,0xA8181818},
            new float[]{0,.32f,.51f,1},Shader.TileMode.CLAMP));
    }
    @Override protected void onDraw(Canvas canvas){canvas.drawRect(0,0,getWidth(),getHeight(),paint);}
}
