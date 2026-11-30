package com.fireframe.home;

import android.app.Application;

// Runs before any screen. Records each crash for Safe, then lets Android's own handler do the rest.
public class FireFrameApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Fire OS may unbind notification listeners during an APK update or force-stop.
        // Ask the system to reconnect only when the user has granted listener access.
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            try {
                android.service.notification.NotificationListenerService.requestRebind(
                        new android.content.ComponentName(this, RecentMedia.class));
            } catch (SecurityException ignored) { }
        }
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> {
            try {
                Safe.recordCrash(this);
            } catch (Throwable ignored) {
                // Never throw from here: the crash itself must still get through.
            }
            if (previous != null) previous.uncaughtException(thread, ex);
        });
    }
}
