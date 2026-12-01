package com.fireframe.home;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A TV-safe, fixed five-card discovery shelf and a native-color app library. */
final class PersonalHome {
    final HomeScreen s;
    View profile, firstMovie, selectedMovie;
    FrameLayout history;
    TextView badge, title, genre, hint, shelfTitle, count, dockCaption;
    String rendered;
    static int selected;
    static String focusZone="dock";
    final Map<String,Bitmap> posters=new HashMap<>();
    final List<GradientDrawable> borders=new ArrayList<>();
    PersonalHome(HomeScreen s){this.s=s;}

    TextView text(String value,int size,int color) {
        TextView view=new TextView(s.ctx);s.style(view,size,s.medium);view.setText(value);view.setTextColor(color);return view;
    }
    void build() {
        FrameLayout avatar=s.focusTile(52,1.03f);avatar.setId(View.generateViewId());
        avatar.setContentDescription("Your profile and settings");
        ImageView image=new ImageView(s.ctx);image.setImageResource(s.ctx.getResources().getIdentifier("profile_avatar","drawable",s.ctx.getPackageName()));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View v,Outline o){o.setOval(0,0,v.getWidth(),v.getHeight());}});
        image.setClipToOutline(true);avatar.addView(image,new FrameLayout.LayoutParams(s.px(76),s.px(76),Gravity.CENTER));
        avatar.setOnClickListener(v->s.openSettingsMenu(v));s.base.addView(avatar,s.at(72,46,98,98));profile=avatar;
        s.base.addView(text("FireExtinguisher",36,0xFFF2F5FF),s.at(194,62,800,50));
        s.base.addView(text("Movies and apps, all in one place.",21,0xFFACBBD3),s.at(196,116,1000,34));
        s.imageBtn.setVisibility(View.GONE);
        badge=text("DISCOVER SOMETHING NEW",20,0xFFBDD0FF);badge.setLetterSpacing(.12f);s.base.addView(badge,s.at(112,184,1600,32));
        title=text("Your next favorite starts here.",54,0xFFF6F8FF);title.setTypeface(s.semibold);title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);s.base.addView(title,s.at(108,224,1690,122));
        genre=text("",24,0xFFC5D1E6);s.base.addView(genre,s.at(112,352,1690,38));
        hint=text("OK opens CinemaHQ · Search for the selected title",20,0xFF9EAFCA);s.base.addView(hint,s.at(112,390,1690,30));
        shelfTitle=text("New on providers",24,0xFFEEF2FC);s.base.addView(shelfTitle,s.at(112,422,1200,34));
        count=text("",21,0xFFADBFDC);count.setGravity(Gravity.RIGHT);s.base.addView(count,s.at(1530,422,280,34));
        history=new FrameLayout(s.ctx);history.setClipChildren(false);history.setClipToPadding(false);
        s.base.addView(history,s.at(110,440,1700,400));
        dockCaption=text("Recently used apps",20,0xFFB8C8E5);dockCaption.setGravity(Gravity.CENTER);
        s.base.addView(dockCaption,s.at(300,844,1320,28));
        refresh();
    }
    void refresh(){if(history==null)return;render();MovieCatalog.refresh(s.ctx,this::render);}
    void details(JSONObject movie) {
        badge.setText("FILM"+(movie.optString("year").isEmpty()?"":"  ·  "+movie.optString("year")));
        title.setText(movie.optString("title"));
        String categories=movie.optString("genres");
        genre.setText((categories.isEmpty()?"Newly listed":categories)+"  ·  "+movie.optString("source"));
        hint.setText("OK opens CinemaHQ · Search for the selected title");
        dockCaption.setText("Recently used apps");
    }
    void render() {
        if(history==null)return;
        JSONArray movies=MovieCatalog.items(s.ctx);
        String state=movies.toString()+s.prefs.getString("catalog_status","")+"#"+selected;
        if(state.equals(rendered))return;
        View focus=s.findFocus();boolean restore=focus!=null&&isInShelf(focus);
        rendered=state;history.removeAllViews();firstMovie=null;selectedMovie=null;posters.clear();borders.clear();
        if(movies.length()==0) {
            badge.setText("DISCOVER SOMETHING NEW");title.setText("Your next favorite starts here.");
            genre.setText("HDHub  ·  4KHDHub");count.setText("");
            String status=s.prefs.getString("catalog_status","");hint.setText(status.isEmpty()?"Loading fresh picks…":status);
            FrameLayout open=actionSurface("Open CinemaHQ",AppVisuals.DEFAULT,440,128);
            open.setOnClickListener(v->s.launch("com.app.mlounge","CinemaHQ"));history.addView(open,s.at(630,100,440,128));
            firstMovie=open;selectedMovie=open;wireFocus();return;
        }
        int n=Math.min(5,movies.length());selected=Math.min(selected,n-1);count.setText(n+" movies");details(movies.optJSONObject(selected));
        if(!s.prefs.getString("catalog_status","").isEmpty())hint.setText(s.prefs.getBoolean("catalog_from_cache",false)?"Saved picks · Providers are temporarily unavailable":"Some provider listings are temporarily unavailable");
        LinearLayout row=new LinearLayout(s.ctx);row.setGravity(Gravity.CENTER);row.setClipChildren(false);row.setClipToPadding(false);
        // Each 304px focus slot contains the poster, border, lift, and shadow. No viewport edge can crop it.
        for(int i=0;i<n;i++) {
            JSONObject movie=movies.optJSONObject(i);if(movie==null)continue;final int index=i;
            FrameLayout slot=new FrameLayout(s.ctx);slot.setFocusable(true);slot.setFocusableInTouchMode(true);slot.setClickable(true);
            slot.setClipChildren(false);slot.setClipToPadding(false);slot.setId(View.generateViewId());
            slot.setContentDescription(movie.optString("title")+", "+movie.optString("source")+", open CinemaHQ");
            FrameLayout panel=new FrameLayout(s.ctx);panel.setClipToOutline(true);panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            GradientDrawable border=new GradientDrawable();border.setColor(0xFF1B2943);border.setCornerRadius(s.px(25));
            border.setStroke(s.px(i==selected?3:1),i==selected?0xFFE0E9FF:0x55586B8C);panel.setBackground(border);borders.add(border);
            slot.addView(panel,s.at(32,14,240,340));panel.setElevation(s.px(4));
            ImageView artwork=new ImageView(s.ctx);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);s.rounded(artwork,20);
            Bitmap bitmap=null;String file=movie.optString("art");
            if(!file.isEmpty()) {
                bitmap=BitmapFactory.decodeFile(new File(s.ctx.getFilesDir(),new File(file).getName()).getPath());
                if(bitmap!=null){posters.put(file,bitmap);artwork.setImageBitmap(bitmap);}
            }
            FrameLayout.LayoutParams art=new FrameLayout.LayoutParams(-1,-1);art.setMargins(s.px(5),s.px(5),s.px(5),s.px(5));panel.addView(artwork,art);
            if(bitmap==null){TextView fallback=text(movie.optString("title"),26,0xFFE8EEFB);fallback.setGravity(Gravity.CENTER);fallback.setPadding(s.px(18),0,s.px(18),0);panel.addView(fallback,new FrameLayout.LayoutParams(-1,-1));}
            final int accent=AppVisuals.fromBitmap(bitmap,AppVisuals.DEFAULT);
            TextView label=text(movie.optString("title"),22,0xFFCED9ED);label.setSingleLine();label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setGravity(Gravity.CENTER);
            slot.addView(label,s.at(10,366,284,34));
            slot.setOnFocusChangeListener((v,has)->{
                if(has)for(GradientDrawable other:borders)other.setStroke(s.px(other==border?3:1),other==border?AppVisuals.mix(accent,0xFFFFFFFF,.66f):0x55586B8C);
                panel.animate().translationY(has?-s.px(5):0).setDuration(150).start();
                panel.setElevation(s.px(has?12:4));label.setTextColor(has?0xFFFFFFFF:0xFFCED9ED);
                if(has){selected=index;selectedMovie=slot;details(movie);badge.setTextColor(AppVisuals.mix(accent,0xFFFFFFFF,.58f));AmbientBackdrop.select(accent);wireFocus();}
            });
            slot.setOnClickListener(v->{android.widget.Toast.makeText(s.ctx,"In CinemaHQ, search for: "+movie.optString("title"),android.widget.Toast.LENGTH_LONG).show();s.launch("com.app.mlounge","CinemaHQ");});
            row.addView(slot,new LinearLayout.LayoutParams(s.px(304),s.px(400)));
            if(firstMovie==null)firstMovie=slot;if(i==selected)selectedMovie=slot;
        }
        if(row.getChildCount()>0){View first=row.getChildAt(0),last=row.getChildAt(row.getChildCount()-1);first.setNextFocusLeftId(first.getId());last.setNextFocusRightId(last.getId());}
        history.addView(row,new FrameLayout.LayoutParams(-1,-1));wireFocus();if(restore&&selectedMovie!=null)selectedMovie.requestFocus();
    }
    void noteUserFocus() {
        if(!s.hasWindowFocus()||!s.layers.isEmpty())return;View focused=s.findFocus();if(focused==null)return;
        if(isInShelf(focused))focusZone="shelf";else if(focused==profile)focusZone="profile";
        else if(focused.getParent()==s.dockRow){focusZone="dock";HomeScreen.lastDock=s.dockRow.indexOfChild(focused);}
    }
    boolean restoreFocus(String zone) {
        if("shelf".equals(zone)&&selectedMovie!=null){selectedMovie.requestFocus();return true;}
        if("profile".equals(zone)&&profile!=null){profile.requestFocus();return true;}return false;
    }
    boolean isInShelf(View view){for(android.view.ViewParent p=view.getParent();p!=null;p=p.getParent())if(p==history)return true;return false;}
    void finishDock() {
        for(View action:new View[]{s.gridBtn,s.settingsBtn})if(action.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)action.getParent()).removeView(action);
        View divider=new View(s.ctx);divider.setBackgroundColor(0x554E638A);
        LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(s.px(1),s.px(70));line.gravity=Gravity.CENTER_VERTICAL;line.leftMargin=s.px(14);line.rightMargin=s.px(14);s.dockRow.addView(divider,line);
        configureAction((FrameLayout)s.gridBtn,"All apps","grid_view");configureAction((FrameLayout)s.settingsBtn,"Settings","settings");
        for(View action:new View[]{s.gridBtn,s.settingsBtn})s.dockRow.addView(action,new LinearLayout.LayoutParams(s.px(84),s.px(132)));
        wireFocus();
    }
    void configureAction(FrameLayout button,String label,String asset) {
        button.removeAllViews();button.setScaleX(1);button.setScaleY(1);button.setContentDescription(label);
        GradientDrawable background=new GradientDrawable();background.setColor(0x00253551);background.setCornerRadius(s.px(22));button.setBackground(background);
        ImageView icon=new ImageView(s.ctx);icon.setImageBitmap(s.bitmap("ui/"+asset+".png"));button.addView(icon,s.at(20,25,44,44));
        TextView name=text(label,18,0xFFCFDCF2);name.setGravity(Gravity.CENTER);button.addView(name,s.at(0,96,84,28));
        button.setOnFocusChangeListener((v,has)->{background.setColor(has?0x99546A96:0x00253551);background.setStroke(s.px(2),has?0xFFDBE7FF:0);if(has){AmbientBackdrop.select(AppVisuals.DEFAULT);dockCaption.setText(label.equals("All apps")?"All apps · Browse your library":"Settings · Make it yours");}});
    }
    void wireFocus() {
        if(profile==null)return;if(selectedMovie!=null)profile.setNextFocusDownId(selectedMovie.getId());profile.setNextFocusLeftId(profile.getId());profile.setNextFocusRightId(profile.getId());
        if(firstMovie!=null&&s.dockRow!=null&&s.dockRow.getChildCount()>0) {
            View down=s.dockRow.getChildAt(0);if(down.getId()==View.NO_ID)down.setId(View.generateViewId());setShelfFocus(history,down.getId());
            for(int i=0;i<s.dockRow.getChildCount();i++)s.dockRow.getChildAt(i).setNextFocusUpId((selectedMovie==null?firstMovie:selectedMovie).getId());
        }
    }
    void setShelfFocus(View view,int down) {
        if(view.isFocusable()){view.setNextFocusUpId(profile.getId());view.setNextFocusDownId(down);}
        if(view instanceof android.view.ViewGroup)for(int i=0;i<((android.view.ViewGroup)view).getChildCount();i++)setShelfFocus(((android.view.ViewGroup)view).getChildAt(i),down);
    }
    FrameLayout actionSurface(String label,int accent,int width,int height) {
        FrameLayout frame=new FrameLayout(s.ctx);frame.setId(View.generateViewId());frame.setFocusable(true);frame.setFocusableInTouchMode(true);frame.setClickable(true);
        GradientDrawable panel=new GradientDrawable();panel.setColor(0x991B2943);panel.setCornerRadius(s.px(26));frame.setBackground(panel);
        TextView name=text(label,28,0xFFF1F5FF);name.setGravity(Gravity.CENTER);frame.addView(name,new FrameLayout.LayoutParams(-1,-1));
        frame.setOnFocusChangeListener((v,has)->{panel.setStroke(s.px(2),has?0xFFEAF1FF:0x334B6083);if(has)AmbientBackdrop.select(accent);});return frame;
    }
    FrameLayout appSurface(String pkg,String label,int width,int height,boolean dock) {
        int accent=AppVisuals.color(s.ctx,pkg);
        FrameLayout tile=new FrameLayout(s.ctx);tile.setId(View.generateViewId());tile.setFocusable(true);tile.setFocusableInTouchMode(true);tile.setClickable(true);tile.setContentDescription(label);
        tile.setClipChildren(false);tile.setClipToPadding(false);
        GradientDrawable panel=new GradientDrawable();panel.setCornerRadius(s.px(dock?24:28));panel.setColor(dock?0x00233653:0xA51B2944);panel.setStroke(s.px(1),dock?0x00233653:0x38516A93);tile.setBackground(panel);
        ImageView icon=new ImageView(s.ctx);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setImageBitmap(AppVisuals.icon(s.ctx,pkg));
        int iw=dock?(s.compact()?84:92):132,ih=dock?iw:112,iy=dock?(s.compact()?9:5):24;
        tile.addView(icon,s.at((width-iw)/2,iy,iw,ih));
        TextView name=text(label,dock?20:23,0xFFD6E2F7);name.setGravity(Gravity.CENTER);
        if(dock)name.setSingleLine();else name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(name,s.at(dock?6:16,dock?100:144,width-(dock?12:32),dock?28:54));
        boolean never=dock?s.look.labelsNever():"off".equals(s.prefs.getString("drawer_labels","on"));
        boolean onFocus=dock&&s.look.labelsOnFocus();
        float centered=s.px((height-ih)/2f-iy);
        if(never){name.setVisibility(View.GONE);icon.setTranslationY(centered);}
        else if(onFocus){name.setAlpha(0);icon.setTranslationY(centered);}
        tile.setOnFocusChangeListener((v,has)->{
            panel.setColor(has?AppVisuals.mix(0xFF18243D,accent,.30f):(dock?0x00233653:0xA51B2944));
            panel.setStroke(s.px(has?2:1),has?AppVisuals.mix(accent,0xFFFFFFFF,.70f):(dock?0:0x38516A93));
            tile.animate().translationY(has?-s.px(4):0).setDuration(140).start();name.setTextColor(has?0xFFFFFFFF:0xFFD6E2F7);
            if(onFocus&&!never){name.animate().alpha(has?1:0).setDuration(140).start();icon.animate().translationY(has?0:centered).setDuration(140).start();}
            if(has){
                AmbientBackdrop.select(accent);if(dock)dockCaption.setText("Recently used · "+label);
                else tile.post(()->{if(tile.getWidth()>0)tile.requestRectangleOnScreen(new android.graphics.Rect(0,-s.px(12),tile.getWidth(),tile.getHeight()+s.px(16)),false);});
            }
        });return tile;
    }
    FrameLayout libraryTile(String pkg,String label,int width,int height){return appSurface(pkg,label,width,height,false);}
    View appTile(String pkg,String label) {
        FrameLayout tile=appSurface(pkg,label,s.tileW(),s.tileH(),true);
        tile.setOnClickListener(v->s.launch(pkg,label));tile.setOnLongClickListener(v->{s.appMenu(v,pkg,HomeScreen.DOCK,null);return true;});
        tile.setOnKeyListener((v,key,event)->{if(key!=android.view.KeyEvent.KEYCODE_MENU)return false;if(event.getAction()==android.view.KeyEvent.ACTION_UP)s.appMenu(v,pkg,HomeScreen.DOCK,null);return true;});return tile;
    }
    List<String> recentApps(Map<String,String> installed) {
        Map<String,Long> last=new HashMap<>();
        try {
            UsageStatsManager usage=(UsageStatsManager)s.ctx.getSystemService(android.content.Context.USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();
            for(UsageStats stat:usage.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,now-7L*86400000,now))
                if(stat.getLastTimeUsed()>0 && installed.containsKey(stat.getPackageName())) last.put(stat.getPackageName(),Math.max(last.containsKey(stat.getPackageName())?last.get(stat.getPackageName()):0,stat.getLastTimeUsed()));
        } catch(RuntimeException ignored) { }
        List<String> result=new ArrayList<>(last.keySet());
        java.util.Collections.sort(result,(a,b)->Long.compare(last.get(b),last.get(a)));
        // Launcher records remain a fallback when usage access is unavailable.
        for(String pkg:s.prefs.getString("recent_apps","").split(",")) if(installed.containsKey(pkg)&&!result.contains(pkg)) result.add(pkg);
        if(result.size()>6) return new ArrayList<>(result.subList(0,6));
        return result;
    }
}
