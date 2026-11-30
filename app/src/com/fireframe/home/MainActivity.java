package com.fireframe.home;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewTreeObserver;

// FireFrame as an app: the Home screen in a window of its own. See HomeScreen for everything else.
public class MainActivity extends Activity {
    HomeScreen screen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Safe.active(this)) {
            // After repeated crashes only the app list opens FireFrame; anything else (Home, boot) leaves
            // Amazon's home screen alone. The app list's launch counts as the user wanting it back.
            if (!getIntent().hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)) {
                finish();
                return;
            }
            Safe.clear(this);
        }
        screen = new HomeScreen(this);
        screen.applyExtras(getIntent());
        setContentView(screen);
        android.widget.FrameLayout splash = new android.widget.FrameLayout(this);
        splash.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xFF030507, 0xFF152D49}));
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(getResources().getIdentifier("profile_avatar", "drawable", getPackageName()));
        android.widget.FrameLayout.LayoutParams image = new android.widget.FrameLayout.LayoutParams(screen.px(230), screen.px(230), android.view.Gravity.CENTER);
        splash.addView(logo, image);
        screen.addView(splash, new android.widget.FrameLayout.LayoutParams(-1, -1));
        splash.postDelayed(() -> splash.animate().alpha(0f).setDuration(350)
                .withEndAction(() -> screen.removeView(splash)).start(), 500);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        screen.applyExtras(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen == null) return; // finished in onCreate by the crash guard, see there
        HomeService.pausedUntil = 0;
        HomeWatcher.start(this);
        screen.onShown(false);
        screen.post(screen.welcome::startIfFresh);
        // Once this has drawn, the overlay covering Amazon's launcher can step aside. Not sooner, or
        // Amazon's launcher shows through for a moment.
        screen.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                screen.getViewTreeObserver().removeOnPreDrawListener(this);
                screen.postDelayed(HomeService::appShown, 150);
                return true;
            }
        });
    }

    // Fire TV starts on Amazon's home screen; this opens FireFrame as soon as the TV has booted, or FireFrame has updated.
    public static class Boot extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            HomeWatcher.start(c);
            // A new version likely fixes whatever crashed, so an update ends the crash guard's pause.
            if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) Safe.clear(c);
            if (Safe.active(c)) return; // after repeated crashes, leave Amazon's home screen alone
            c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }
}
