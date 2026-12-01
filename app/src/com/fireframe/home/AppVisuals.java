package com.fireframe.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/** Small, shared native-color icons keep the TV drawer quick and memory bounded. */
final class AppVisuals {
    static final int DEFAULT = 0xFF627DFF;
    static final LruCache<String, Bitmap> icons = new LruCache<>(40);
    static final java.util.Map<String,Integer> colors = new java.util.HashMap<>();

    static Bitmap icon(Context context, String pkg) {
        Bitmap cached = icons.get(pkg);
        if (cached != null) return cached;
        try {
            Drawable drawable = context.getPackageManager().getApplicationIcon(pkg);
            Bitmap bitmap = Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            int width = Math.max(1,drawable.getIntrinsicWidth()), height = Math.max(1,drawable.getIntrinsicHeight());
            float scale = 144f / Math.max(width,height);
            int w = Math.max(1,Math.round(width*scale)), h = Math.max(1,Math.round(height*scale));
            drawable.setBounds((144-w)/2,(144-h)/2,(144+w)/2,(144+h)/2);
            drawable.draw(canvas); icons.put(pkg,bitmap); return bitmap;
        } catch (Exception ignored) { return null; }
    }
    static int color(Context context, String pkg) {
        Integer cached = colors.get(pkg);
        if (cached != null) return cached;
        int accent;
        if (pkg.equals(context.getPackageName())) accent=0xFFFF654B;
        else if (pkg.contains("netflix")) accent=0xFFFF344F;
        else if (pkg.contains("youtube")) accent=0xFFFF484F;
        else if (pkg.equals("com.app.mlounge")) accent=0xFFAA70FF;
        else if (pkg.contains("firebat") || pkg.contains("amazonvideo")) accent=0xFF16B9EE;
        else if (pkg.contains("disney")) accent=0xFF4E7EFF;
        else if (pkg.contains("spotify")) accent=0xFF28D982;
        else if (pkg.contains("surfshark")) accent=0xFF28D9CB;
        else if (pkg.equals("com.amazon.venezia")) accent=0xFFFFAF45;
        else accent=fromBitmap(icon(context,pkg),DEFAULT);
        colors.put(pkg,accent); return accent;
    }
    static int fromBitmap(Bitmap bitmap, int fallback) {
        if(bitmap==null || bitmap.isRecycled()) return fallback;
        float[] hsv = new float[3];
        double red=0,green=0,blue=0,total=0;
        int dx=Math.max(1,bitmap.getWidth()/24),dy=Math.max(1,bitmap.getHeight()/24);
        for(int y=0;y<bitmap.getHeight();y+=dy)for(int x=0;x<bitmap.getWidth();x+=dx) {
            int c=bitmap.getPixel(x,y); if(Color.alpha(c)<160)continue;
            Color.colorToHSV(c,hsv);
            if(hsv[1]<.28f || hsv[2]<.22f)continue;
            double weight=hsv[1]*hsv[1]*hsv[2];
            red+=Color.red(c)*weight;green+=Color.green(c)*weight;blue+=Color.blue(c)*weight;total+=weight;
        }
        if(total<1)return fallback;
        Color.colorToHSV(Color.rgb((int)(red/total),(int)(green/total),(int)(blue/total)),hsv);
        hsv[1]=Math.max(.58f,Math.min(.85f,hsv[1]));hsv[2]=.96f;
        return Color.HSVToColor(hsv);
    }
    static int mix(int a,int b,float amount) {
        float t=Math.max(0,Math.min(1,amount));
        return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    static void clear() {icons.evictAll();colors.clear();}
}
