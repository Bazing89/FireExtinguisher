package com.fireframe.home;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** One shared accent smoothly follows focus across Home, its overlay, and the app library. */
final class AmbientBackdrop extends View {
    static int selectedColor=AppVisuals.DEFAULT;
    static final List<WeakReference<AmbientBackdrop>> surfaces=new ArrayList<>();
    final HomeScreen s;
    final boolean opaque;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    int shownColor=selectedColor;
    ValueAnimator animation;
    AmbientBackdrop(HomeScreen s,boolean opaque) {super(s.ctx);this.s=s;this.opaque=opaque;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();shownColor=selectedColor;surfaces.add(new WeakReference<>(this));invalidate();
    }
    @Override protected void onDetachedFromWindow() {
        if(animation!=null)animation.cancel();
        for(int i=surfaces.size()-1;i>=0;i--)if(surfaces.get(i).get()==null||surfaces.get(i).get()==this)surfaces.remove(i);
        super.onDetachedFromWindow();
    }
    static void select(int color) {
        selectedColor=color;
        for(int i=surfaces.size()-1;i>=0;i--) {
            AmbientBackdrop surface=surfaces.get(i).get();
            if(surface==null)surfaces.remove(i);else surface.transition(color);
        }
    }
    void transition(int color) {
        if(animation!=null)animation.cancel();
        if(shownColor==color)return;
        int from=shownColor;
        animation=ValueAnimator.ofFloat(0f,1f);animation.setDuration(340);
        animation.addUpdateListener(v->{shownColor=AppVisuals.mix(from,color,(float)v.getAnimatedValue());invalidate();});animation.start();
    }
    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(),h=getHeight();if(w==0||h==0)return;
        int dark=0xFF070B17;
        boolean solid=opaque||"gradient".equals(s.prefs.getString("bg_source","gradient"));
        int left=solid?dark:0xA8070B17;
        int middle=AppVisuals.mix(dark,shownColor,.18f),right=AppVisuals.mix(dark,shownColor,.43f);
        if(!solid){middle=(middle&0xFFFFFF)|0xB8000000;right=(right&0xFFFFFF)|0xB8000000;}
        paint.setShader(new LinearGradient(0,0,w,h*.5f,new int[]{left,middle,right},new float[]{0,.47f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
        paint.setShader(new RadialGradient(w*.78f,h*.28f,w*.66f,new int[]{(shownColor&0xFFFFFF)|0x65000000,0},null,Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
        paint.setShader(new RadialGradient(w*.12f,h*.95f,w*.42f,new int[]{(shownColor&0xFFFFFF)|0x25000000,0},null,Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
    }
}
