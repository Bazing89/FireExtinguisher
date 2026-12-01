package com.fireframe.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** Catalog metadata is cached on-device. Requests never visit video or file-hosting pages. */
final class MovieCatalog {
    static final String HD="https://new15.hdhub4u.cl/", FOUR="https://4khdhub.one/";
    static final long FRESH=6*60*60*1000L;
    static boolean fetching;
    static long attempted;
    static final List<Runnable> waiting=new ArrayList<>();
    static SharedPreferences prefs(Context c) {return c.getSharedPreferences("fireframe",Context.MODE_PRIVATE);}
    static JSONArray items(Context c) {
        try {return new JSONArray(prefs(c).getString("catalog_movies","[]"));}catch(Exception e){return new JSONArray();}
    }
    static synchronized void refresh(Context c,Runnable done) {
        Context app=c.getApplicationContext();long now=System.currentTimeMillis();
        if(prefs(app).getInt("catalog_schema",0)==2 && now-prefs(app).getLong("catalog_at",0)<FRESH && items(app).length()>0)return;
        if(fetching) {if(waiting.size()<8)waiting.add(done);return;}
        if(now-attempted<60000)return;
        attempted=now;fetching=true;waiting.add(done);
        new Thread(()-> {
            List<CatalogParser.Movie> hd=new ArrayList<>(),four=new ArrayList<>();
            List<String> errors=new ArrayList<>();
            try {hd=CatalogParser.parse(new String(read(HD,2500000),"UTF-8"),HD,"HDHub");if(hd.isEmpty())errors.add("HDHub: no movie listings");}
            catch(Exception e){errors.add("HDHub: "+e.getClass().getSimpleName());}
            try {four=CatalogParser.parse(new String(read(FOUR,2500000),"UTF-8"),FOUR,"4KHDHub");if(four.isEmpty())errors.add("4KHDHub: no movie listings");}
            catch(Exception e){errors.add("4KHDHub: "+e.getClass().getSimpleName());}
            List<CatalogParser.Movie> movies=CatalogParser.merge(hd,four,5);
            if(!movies.isEmpty()) {
                JSONArray list=new JSONArray(),previous=items(app);
                for(CatalogParser.Movie m:movies) {
                    try {
                        String file="catalog-"+Integer.toHexString(m.poster.hashCode())+".jpg";
                        File target=new File(app.getFilesDir(),file);
                        if(!target.exists()) {
                            try {
                                byte[] data=read(m.poster,2500000);
                                BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
                                BitmapFactory.decodeByteArray(data,0,data.length,options);options.inJustDecodeBounds=false;
                                options.inSampleSize=1;while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>700)options.inSampleSize*=2;
                                Bitmap bitmap=BitmapFactory.decodeByteArray(data,0,data.length,options);
                                if(bitmap!=null) {
                                    try(FileOutputStream out=new FileOutputStream(target)){bitmap.compress(Bitmap.CompressFormat.JPEG,88,out);}
                                    bitmap.recycle();
                                }
                            }catch(Exception|OutOfMemoryError ignored) { }
                        }
                        String overview="";
                        for(int i=0;i<previous.length();i++) {
                            JSONObject old=previous.optJSONObject(i);
                            if(old!=null&&m.title.equals(old.optString("title"))&&m.year.equals(old.optString("year")))overview=old.optString("overview");
                        }
                        if(SynopsisParser.allowed(m.page))try {
                            String fresh=SynopsisParser.parse(new String(read(m.page,2500000),"UTF-8"));
                            if(!fresh.isEmpty())overview=fresh;
                        }catch(Exception ignored) { }
                        list.put(new JSONObject().put("overview",overview).put("title",m.title).put("year",m.year).put("source",m.source)
                                .put("genres",m.genres).put("page",m.page).put("poster",m.poster)
                                .put("art",target.exists()?file:""));
                    }catch(Exception ignored) { }
                }
                android.util.Log.i("FireExtinguisherCatalog","Loaded "+list.length()+" movie listings");
                prefs(app).edit().putString("catalog_movies",list.toString()).putLong("catalog_at",System.currentTimeMillis()).putInt("catalog_schema",2).apply();
                java.util.Set<String> keep=new java.util.HashSet<>();
                for(int i=0;i<list.length();i++)keep.add(list.optJSONObject(i).optString("art"));
                File[] files=app.getFilesDir().listFiles();
                if(files!=null)for(File f:files)if(f.getName().startsWith("catalog-")&&!keep.contains(f.getName()))f.delete();
            }
            if(!errors.isEmpty())android.util.Log.w("FireExtinguisherCatalog",android.text.TextUtils.join("; ",errors));
            prefs(app).edit().putString("catalog_status",movies.isEmpty()?"Catalog unavailable. Try again shortly.":errors.isEmpty()?"":"Some provider listings are unavailable.")
                    .putBoolean("catalog_from_cache",movies.isEmpty()).putString("catalog_diagnostic",android.text.TextUtils.join("; ",errors)).apply();
            List<Runnable> callbacks;
            synchronized(MovieCatalog.class){fetching=false;callbacks=new ArrayList<>(waiting);waiting.clear();}
            Handler ui=new Handler(Looper.getMainLooper());for(Runnable callback:callbacks)ui.post(callback);
        },"Movie catalog").start();
    }
    static byte[] read(String address,int limit) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
        c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Android TV) FireExtinguisher/1.3");
        try {
            int code=c.getResponseCode();if(code!=200)throw new java.io.IOException("HTTP "+code);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[16384];int n;
                while((n=in.read(buffer))!=-1){if(out.size()+n>limit)throw new java.io.IOException("Response too large");out.write(buffer,0,n);}
                return out.toByteArray();
            }
        }finally{c.disconnect();}
    }
}
