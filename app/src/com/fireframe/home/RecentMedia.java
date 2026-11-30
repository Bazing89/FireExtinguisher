package com.fireframe.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stores only playback metadata on this device. Notification contents are never read. */
public class RecentMedia extends NotificationListenerService {
    final Map<MediaController, MediaController.Callback> callbacks = new HashMap<>();
    MediaSessionManager manager;
    final Handler main = new Handler(Looper.getMainLooper());
    final MediaSessionManager.OnActiveSessionsChangedListener changed = this::watch;

    @Override public void onListenerConnected() {
        manager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        try {
            ComponentName component = new ComponentName(this, RecentMedia.class);
            manager.addOnActiveSessionsChangedListener(changed, component, main);
            watch(manager.getActiveSessions(component));
        } catch (SecurityException ignored) { }
    }

    void watch(List<MediaController> sessions) {
        for (Map.Entry<MediaController, MediaController.Callback> e : callbacks.entrySet())
            e.getKey().unregisterCallback(e.getValue());
        callbacks.clear();
        if (sessions == null) return;
        for (MediaController c : sessions) {
            MediaController.Callback callback = new MediaController.Callback() {
                @Override public void onMetadataChanged(MediaMetadata m) { capture(c); }
                @Override public void onPlaybackStateChanged(PlaybackState state) { capture(c); }
            };
            callbacks.put(c, callback);
            c.registerCallback(callback, main);
            capture(c);
        }
    }

    void capture(MediaController controller) {
        MediaMetadata m = controller.getMetadata();
        PlaybackState state = controller.getPlaybackState();
        if (m == null || state == null || state.getState() != PlaybackState.STATE_PLAYING) return;
        String pkg = controller.getPackageName();
        if (getPackageManager().getLeanbackLaunchIntentForPackage(pkg) == null
                && getPackageManager().getLaunchIntentForPackage(pkg) == null) return;
        String appLabel = pkg;
        try { appLabel = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString(); }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        String title = m.getString(MediaMetadata.METADATA_KEY_TITLE);
        if (!TitleRules.usable(title, appLabel)) title = m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        if (!TitleRules.usable(title, appLabel)) return;
        final String name = title.trim();
        final String sub = m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        Bitmap art = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        final Bitmap picture = art;
        // Serialize history and image writes; no artwork downloads or account access.
        writer.execute(() -> save(pkg, name, sub, picture));
    }

    final java.util.concurrent.ExecutorService writer = java.util.concurrent.Executors.newSingleThreadExecutor();
    void save(String pkg, String title, String subtitle, Bitmap art) {
        try {
            SharedPreferences prefs = getSharedPreferences("fireframe", MODE_PRIVATE);
            JSONArray old = new JSONArray(prefs.getString("watch_history", "[]"));
            JSONObject item = new JSONObject().put("package", pkg).put("title", title)
                    .put("subtitle", subtitle == null ? "" : subtitle).put("at", System.currentTimeMillis());
            String file = "watch-" + Integer.toHexString((pkg + "\n" + title).hashCode()) + ".jpg";
            File target = new File(getFilesDir(), file);
            if (art != null && !art.isRecycled()) {
                float scale = Math.min(1f, 640f / Math.max(art.getWidth(), art.getHeight()));
                Bitmap small = Bitmap.createScaledBitmap(art, Math.max(1, (int)(art.getWidth()*scale)), Math.max(1, (int)(art.getHeight()*scale)), true);
                try (FileOutputStream out = new FileOutputStream(target)) { small.compress(Bitmap.CompressFormat.JPEG, 85, out); }
                if (small != art) small.recycle();
            }
            if (target.exists()) item.put("art", file);
            JSONArray next = new JSONArray().put(item);
            for (int i = 0; i < old.length() && next.length() < 8; i++) {
                JSONObject previous = old.getJSONObject(i);
                if (!pkg.equals(previous.optString("package")) || !title.equals(previous.optString("title"))) next.put(previous);
            }
            prefs.edit().putString("watch_history", next.toString()).apply();
            java.util.Set<String> keep = new java.util.HashSet<>();
            for (int i=0; i<next.length(); i++) keep.add(next.getJSONObject(i).optString("art"));
            File[] files = getFilesDir().listFiles();
            if (files != null) for (File f : files) if (f.getName().startsWith("watch-") && !keep.contains(f.getName())) f.delete();
        } catch (Exception | OutOfMemoryError ignored) { }
    }

    @Override public void onDestroy() {
        if (manager != null) manager.removeOnActiveSessionsChangedListener(changed);
        for (Map.Entry<MediaController, MediaController.Callback> e : callbacks.entrySet()) e.getKey().unregisterCallback(e.getValue());
        writer.shutdown();
        super.onDestroy();
    }
}
