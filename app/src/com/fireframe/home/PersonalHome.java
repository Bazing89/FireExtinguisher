package com.fireframe.home;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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

/** The personal profile, cinematic catalog shelf, and compact recent-app dock. */
final class PersonalHome {
    final HomeScreen s;
    View profile, firstMovie, selectedMovie;
    FrameLayout history;
    TextView badge, title, genre, source, hint, shelfTitle;
    String rendered;
    static int selected;
    static String focusZone = "dock";
    final Map<String,android.graphics.Bitmap> posters = new HashMap<>();
    final List<GradientDrawable> borders = new ArrayList<>();
    PersonalHome(HomeScreen s) { this.s = s; }

    void build() {
        FrameLayout avatar = s.focusTile(56, 1.06f);
        avatar.setId(View.generateViewId());
        avatar.setContentDescription("Your profile and settings");
        ImageView image = new ImageView(s.ctx);
        image.setImageResource(s.ctx.getResources().getIdentifier("profile_avatar", "drawable", s.ctx.getPackageName()));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setOval(0,0,v.getWidth(),v.getHeight()); }
        });
        image.setClipToOutline(true);
        avatar.addView(image,new FrameLayout.LayoutParams(s.px(78),s.px(78),Gravity.CENTER));
        avatar.setOnClickListener(v->s.openSettingsMenu(v));
        s.base.addView(avatar,s.at(72,48,98,98));profile=avatar;
        s.imageBtn.setVisibility(View.GONE);
        badge=text("DISCOVER",24,0xFFECC66E);s.base.addView(badge,s.at(120,305,620,40));
        title=text("Find your next movie.",64,0xFFF6F7FA);
        title.setTypeface(s.semibold);title.setMaxLines(3);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        s.base.addView(title,s.at(116,362,620,230));
        genre=text("",27,0xFFC2CCDA);s.base.addView(genre,s.at(120,607,620,42));
        source=text("",23,0xFF91A4BE);s.base.addView(source,s.at(120,659,620,42));
        hint=text("",22,0xFF91A4BE);s.base.addView(hint,s.at(120,713,620,68));
        shelfTitle=text("New on providers",27,0xFFAFBDD0);s.base.addView(shelfTitle,s.at(844,260,960,45));
        history=new FrameLayout(s.ctx);history.setClipChildren(false);
        s.base.addView(history,s.at(814,305,1040,450));
        refresh();
    }
    TextView text(String value,int size,int color) {
        TextView v=new TextView(s.ctx);s.style(v,size,s.medium);v.setText(value);v.setTextColor(color);return v;
    }
    void refresh() {
        if(history==null)return;
        render();MovieCatalog.refresh(s.ctx,this::render);
    }
    void details(JSONObject movie) {
        badge.setText("FILM"+(movie.optString("year").isEmpty()?"":"  ·  "+movie.optString("year")));
        title.setText(movie.optString("title"));
        genre.setText(movie.optString("genres").isEmpty()?"New provider listing":movie.optString("genres"));
        source.setText(movie.optString("source"));
        hint.setText("Select to open CinemaHQ");
    }
    void render() {
        if(history==null)return;
        JSONArray movies=MovieCatalog.items(s.ctx);
        String state=movies.toString()+s.prefs.getString("catalog_status","")+"#"+selected;
        if(state.equals(rendered))return;
        View focus=s.findFocus();boolean restore=focus!=null&&isInShelf(focus);
        rendered=state;history.removeAllViews();firstMovie=null;selectedMovie=null;posters.clear();borders.clear();
        if(movies.length()==0) {
            badge.setText("DISCOVER");title.setText("Find your next movie.");
            genre.setText("Five fresh picks from your providers.");
            source.setText("HDHub  ·  4KHDHub");
            String status=s.prefs.getString("catalog_status","");
            hint.setText(status.isEmpty()?"Loading the latest listings…":status);
            FrameLayout open=s.focusTile(24,1.025f);
            TextView label=text("Open CinemaHQ",30,0xFFE6EBF3);label.setGravity(Gravity.CENTER);
            open.addView(label,new FrameLayout.LayoutParams(-1,-1));open.setId(View.generateViewId());
            open.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0x55304C6D,0x33233B59}));
            open.setOnClickListener(v->s.launch("com.app.mlounge","CinemaHQ"));
            history.addView(open,s.at(25,145,470,125));firstMovie=open;selectedMovie=open;
            wireFocus();return;
        }
        selected=Math.min(selected,movies.length()-1);details(movies.optJSONObject(selected));
        if(!s.prefs.getString("catalog_status","").isEmpty()) hint.setText(s.prefs.getBoolean("catalog_from_cache",false)
                ?"Cached listings  ·  Select to open CinemaHQ":"Some providers unavailable  ·  Select to open CinemaHQ");
        LinearLayout row=new LinearLayout(s.ctx);row.setPadding(s.px(22),s.px(20),s.px(22),s.px(25));row.setClipChildren(false);
        for(int i=0;i<Math.min(5,movies.length());i++) {
            JSONObject movie=movies.optJSONObject(i);if(movie==null)continue;
            final int index=i;
            FrameLayout card=new FrameLayout(s.ctx);card.setFocusable(true);card.setFocusableInTouchMode(true);
            card.setClickable(true);card.setId(View.generateViewId());card.setContentDescription(movie.optString("title")+", "+movie.optString("source")+", open CinemaHQ");
            GradientDrawable border=new GradientDrawable();border.setColor(0xFF152134);border.setCornerRadius(s.px(25));
            border.setStroke(s.px(3),i==selected?0xFFF0C45C:0x00303D52);card.setBackground(border);borders.add(border);
            ImageView art=new ImageView(s.ctx);art.setScaleType(ImageView.ScaleType.CENTER_CROP);s.rounded(art,20);
            String file=movie.optString("art");
            if(!file.isEmpty()) {
                android.graphics.Bitmap b=BitmapFactory.decodeFile(new File(s.ctx.getFilesDir(),new File(file).getName()).getPath());
                if(b!=null){posters.put(file,b);art.setImageBitmap(b);}
            }
            FrameLayout.LayoutParams picture=new FrameLayout.LayoutParams(-1,-1);picture.setMargins(s.px(5),s.px(5),s.px(5),s.px(5));
            card.addView(art,picture);
            if(art.getDrawable()==null) {
                TextView fallback=text(movie.optString("title"),27,0xFFCED9E8);fallback.setGravity(Gravity.CENTER);fallback.setPadding(s.px(20),0,s.px(20),0);
                card.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
            }
            card.setOnFocusChangeListener((v,has)-> {
                if(has)for(GradientDrawable other:borders)other.setStroke(s.px(3),other==border?0xFFF0C45C:0x00303D52);
                card.animate().scaleX(has?1.025f:1f).scaleY(has?1.025f:1f).setDuration(140).start();
                if(has){selected=index;selectedMovie=card;details(movie);wireFocus();}
            });
            card.setOnClickListener(v->{android.widget.Toast.makeText(s.ctx,"In CinemaHQ, search for: "+movie.optString("title"),android.widget.Toast.LENGTH_LONG).show();s.launch("com.app.mlounge","CinemaHQ");});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(s.px(242),s.px(370));lp.rightMargin=s.px(22);row.addView(card,lp);
            if(firstMovie==null)firstMovie=card;
            if(i==selected)selectedMovie=card;
        }
        if(row.getChildCount()>0) {
            View first=row.getChildAt(0),last=row.getChildAt(row.getChildCount()-1);
            first.setNextFocusLeftId(first.getId());last.setNextFocusRightId(last.getId());
        }
        HorizontalScrollView scroll=new HorizontalScrollView(s.ctx);scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);scroll.setClipChildren(false);scroll.addView(row);
        history.addView(scroll,new FrameLayout.LayoutParams(-1,-1));wireFocus();
        if(restore&&selectedMovie!=null)selectedMovie.requestFocus();
    }
    void noteUserFocus() {
        if (!s.hasWindowFocus() || !s.layers.isEmpty()) return;
        View focused = s.findFocus();
        if (focused == null) return;
        if (isInShelf(focused)) focusZone = "shelf";
        else if (focused == profile) focusZone = "profile";
        else if (focused.getParent() == s.dockRow) { focusZone = "dock"; HomeScreen.lastDock = s.dockRow.indexOfChild(focused); }
    }
    boolean restoreFocus(String zone) {
        if ("shelf".equals(zone) && selectedMovie != null) { selectedMovie.requestFocus(); return true; }
        if ("profile".equals(zone) && profile != null) { profile.requestFocus(); return true; }
        return false;
    }
    boolean isInShelf(View view) {
        for(android.view.ViewParent parent=view.getParent();parent!=null;parent=parent.getParent())if(parent==history)return true;
        return false;
    }
    void finishDock() {
        for(View action:new View[]{s.gridBtn,s.settingsBtn}) {
            if(action.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)action.getParent()).removeView(action);
        }
        View divider=new View(s.ctx);divider.setBackgroundColor(0x334B617F);
        LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(s.px(1),s.px(68));line.gravity=Gravity.CENTER_VERTICAL;line.leftMargin=s.px(14);line.rightMargin=s.px(14);s.dockRow.addView(divider,line);
        s.gridBtn.setContentDescription("All apps");s.settingsBtn.setContentDescription("Settings");
        for(View action:new View[]{s.gridBtn,s.settingsBtn})s.dockRow.addView(action,new LinearLayout.LayoutParams(s.px(84),s.px(120)));
        wireFocus();
    }
    void wireFocus() {
        if(profile==null)return;
        if(selectedMovie!=null)profile.setNextFocusDownId(selectedMovie.getId());
        profile.setNextFocusLeftId(profile.getId());profile.setNextFocusRightId(profile.getId());
        if(firstMovie!=null&&s.dockRow!=null&&s.dockRow.getChildCount()>0) {
            View down=s.dockRow.getChildAt(0);if(down.getId()==View.NO_ID)down.setId(View.generateViewId());
            setShelfFocus(history,down.getId());
            for(int i=0;i<s.dockRow.getChildCount();i++)s.dockRow.getChildAt(i).setNextFocusUpId((selectedMovie==null?firstMovie:selectedMovie).getId());
        }
    }
    void setShelfFocus(View view,int down) {
        if(view.isFocusable()){view.setNextFocusUpId(profile.getId());view.setNextFocusDownId(down);}
        if(view instanceof android.view.ViewGroup)for(int i=0;i<((android.view.ViewGroup)view).getChildCount();i++)setShelfFocus(((android.view.ViewGroup)view).getChildAt(i),down);
    }
    View appTile(String pkg,String label) {
        FrameLayout tile=s.focusTile(26,1.06f);tile.setId(View.generateViewId());tile.setContentDescription(label);
        ImageView icon=new ImageView(s.ctx);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try{icon.setImageDrawable(s.pm.getApplicationIcon(pkg));}catch(Exception ignored){}
        s.rounded(icon,19);tile.addView(icon,new FrameLayout.LayoutParams(s.px(88),s.px(88),Gravity.CENTER));
        tile.setOnClickListener(v->s.launch(pkg,label));
        tile.setOnLongClickListener(v->{s.appMenu(v,pkg,HomeScreen.DOCK,null);return true;});return tile;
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
