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

final class PersonalHome {
    final HomeScreen s;
    View profile;
    FrameLayout history;
    String rendered;
    PersonalHome(HomeScreen s) { this.s = s; }

    void build() {
        FrameLayout avatar = s.focusTile(60, 1.06f);
        avatar.setId(View.generateViewId());
        avatar.setContentDescription("Your profile and settings");
        ImageView image = new ImageView(s.ctx);
        image.setImageResource(s.ctx.getResources().getIdentifier("profile_avatar", "drawable", s.ctx.getPackageName()));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setOval(0,0,v.getWidth(),v.getHeight()); }
        });
        image.setClipToOutline(true);
        avatar.addView(image, new FrameLayout.LayoutParams(s.px(92),s.px(92), Gravity.CENTER));
        avatar.setOnClickListener(v -> s.openSettingsMenu(v));
        s.base.addView(avatar, s.at(132,56,112,112));
        profile = avatar;
        TextView heading = text("Recently watched", 32, 0xFFF1F4FA);
        s.base.addView(heading,s.at(140,260,-2,48));
        history = new FrameLayout(s.ctx);
        s.base.addView(history,s.at(126,324,1670,290));
        TextView apps = text("Recently used apps", 24, 0xFF9EACC0);
        s.base.addView(apps,s.at(140,632,-2,38));
        refresh();
    }

    TextView text(String value, int size, int color) {
        TextView v = new TextView(s.ctx);
        s.style(v,size,s.medium);v.setText(value);v.setTextColor(color);return v;
    }

    void refresh() {
        if (history == null) return;
        String saved = s.prefs.getString("watch_history","[]");
        if (saved.equals(rendered)) return;
        rendered=saved;history.removeAllViews();
        JSONArray items;
        try { items=new JSONArray(saved); } catch(Exception e) { items=new JSONArray(); }
        Map<String,String> installed = s.installed();
        LinearLayout row = new LinearLayout(s.ctx);
        row.setPadding(s.px(14),s.px(10),s.px(14),s.px(10));
        row.setClipChildren(false);
        for(int i=0;i<items.length();i++) {
            JSONObject item=items.optJSONObject(i);
            if(item==null) continue;
            String pkg=item.optString("package");
            if(!installed.containsKey(pkg) || !TitleRules.usable(item.optString("title"), installed.get(pkg))) continue;
            FrameLayout card=s.focusTile(22,1.025f);
            GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF172536,0xFF0C1420});
            background.setCornerRadius(s.px(22));
            FrameLayout inner=new FrameLayout(s.ctx);inner.setBackground(background);
            inner.setOutlineProvider(ViewOutlineProvider.BACKGROUND);inner.setClipToOutline(true);
            FrameLayout.LayoutParams inset = new FrameLayout.LayoutParams(-1,-1);
            inset.setMargins(s.px(4),s.px(4),s.px(4),s.px(4));
            card.addView(inner,inset);
            String art=item.optString("art");
            if(!art.isEmpty()) {
                ImageView poster=new ImageView(s.ctx);
                poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
                poster.setImageBitmap(BitmapFactory.decodeFile(new File(s.ctx.getFilesDir(),new File(art).getName()).getPath()));
                inner.addView(poster,new FrameLayout.LayoutParams(-1,-1));
            }
            View shade=new View(s.ctx);
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,0xEE050A12}));
            inner.addView(shade,new FrameLayout.LayoutParams(-1,-1));
            TextView title=text(item.optString("title"),25,0xFFF5F7FB);
            title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            inner.addView(title,s.at(24,156,318,66));
            String app=installed.get(pkg);
            TextView label=text("Open " + app,19,0xFFACBED5);
            inner.addView(label,s.at(24,228,320,28));
            card.setContentDescription(item.optString("title")+", open "+app);
            card.setOnClickListener(v->s.launch(pkg,app));
            card.setId(View.generateViewId());
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(s.px(376),s.px(270));lp.rightMargin=s.px(24);
            row.addView(card,lp);
        }
        if(row.getChildCount()==0) {
            FrameLayout empty=new FrameLayout(s.ctx);
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0x66142232,0x2218273C});
            bg.setCornerRadius(s.px(24));bg.setStroke(s.px(1),0x223F5874);empty.setBackground(bg);
            TextView title=text("A little space for your next story.",38,0xFFDCE5EF);
            empty.addView(title,s.at(44,72,-2,58));
            TextView detail=text("Recently watched movies and shows appear here when your apps share playback activity.",23,0xFF91A3B9);
            empty.addView(detail,s.at(44,146,1400,64));
            history.addView(empty,s.at(14,10,1640,260));return;
        }
        HorizontalScrollView scroll=new HorizontalScrollView(s.ctx);scroll.setHorizontalScrollBarEnabled(false);scroll.setClipChildren(false);
        scroll.addView(row);history.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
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
        if(result.size()>8) return new ArrayList<>(result.subList(0,8));
        return result;
    }
}
