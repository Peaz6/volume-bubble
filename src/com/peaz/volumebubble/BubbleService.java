package com.peaz.volumebubble;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.ImageView;

/**
 * Keeps a small round button floating above every app.
 * Tap: opens the system volume panel.
 * Long press: toggles mute on media volume.
 * Drag: move it anywhere, it snaps to the nearest screen edge.
 */
public class BubbleService extends Service {

    static final String ACTION_STOP = "com.peaz.volumebubble.STOP";
    static final String PREFS = "bubble";
    static final String KEY_ENABLED = "enabled";
    private static final String CHANNEL_ID = "bubble";
    private static final int NOTIF_ID = 1;

    private WindowManager windowManager;
    private AudioManager audioManager;
    private ImageView bubble;
    private WindowManager.LayoutParams params;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            prefs().edit().putBoolean(KEY_ENABLED, false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }

        startInForeground();

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (bubble == null) {
            addBubble();
        }
        prefs().edit().putBoolean(KEY_ENABLED, true).apply();
        return START_STICKY;
    }

    /**
     * Some phones (Xiaomi especially) kill every process of an app when
     * recent apps are cleared. If that happens, come back a second later.
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        if (prefs().getBoolean(KEY_ENABLED, false)) {
            PendingIntent pi = PendingIntent.getForegroundService(
                    this, 2, new Intent(this, BubbleService.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            AlarmManager am = getSystemService(AlarmManager.class);
            am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1000, pi);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        if (bubble != null) {
            savePosition();
            windowManager.removeView(bubble);
            bubble = null;
        }
        super.onDestroy();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void startInForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Volume bubble", NotificationManager.IMPORTANCE_MIN);
        channel.setShowBadge(false);
        nm.createNotificationChannel(channel);

        Intent stop = new Intent(this, BubbleService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(
                this, 0, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(
                this, 1, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_volume)
                .setContentTitle("Volume bubble is on")
                .setContentText("Tap the bubble to change volume")
                .setContentIntent(openPi)
                .addAction(new Notification.Action.Builder(null, "Stop", stopPi).build())
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, notification);
        }
    }

    private void addBubble() {
        int size = dp(42);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xCC1E1E1E);
        bg.setStroke(dp(1), 0x55FFFFFF);

        bubble = new ImageView(this);
        bubble.setImageResource(R.drawable.ic_volume);
        bubble.setBackground(bg);
        bubble.setPadding(dp(10), dp(10), dp(10), dp(10));
        bubble.setAlpha(0.8f);
        bubble.setElevation(dp(4));

        params = new WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;

        int[] screen = screenSize();
        params.x = prefs().getInt("x", screen[0] - size);
        params.y = prefs().getInt("y", screen[1] / 3);
        clampToScreen();

        bubble.setOnTouchListener(new DragListener());
        windowManager.addView(bubble, params);
    }

    /** Real screen size in pixels, including the nav bar area. Updates on rotation. */
    private int[] screenSize() {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Rect b = windowManager.getCurrentWindowMetrics().getBounds();
            return new int[] { b.width(), b.height() };
        }
        DisplayMetrics dm = new DisplayMetrics();
        windowManager.getDefaultDisplay().getRealMetrics(dm);
        return new int[] { dm.widthPixels, dm.heightPixels };
    }

    /** Keep the whole bubble inside the screen. */
    private void clampToScreen() {
        int[] screen = screenSize();
        int w = params.width, h = params.height;
        params.x = Math.max(0, Math.min(params.x, screen[0] - w));
        params.y = Math.max(0, Math.min(params.y, screen[1] - h));
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (bubble != null) {
            snapToEdge();
        }
    }

    private void savePosition() {
        prefs().edit().putInt("x", params.x).putInt("y", params.y).apply();
    }

    private void showVolumePanel() {
        audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI);
    }

    private void toggleMute() {
        audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
    }

    private void snapToEdge() {
        int screenWidth = screenSize()[0];
        int middle = params.x + params.width / 2;
        params.x = middle < screenWidth / 2 ? 0 : screenWidth - params.width;
        clampToScreen();
        windowManager.updateViewLayout(bubble, params);
        savePosition();
    }

    private class DragListener implements View.OnTouchListener {
        private final int slop = ViewConfiguration.get(BubbleService.this).getScaledTouchSlop();
        private final long longPress = ViewConfiguration.getLongPressTimeout();
        private int startX, startY;
        private float touchX, touchY;
        private long downTime;
        private boolean dragging;

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = params.x;
                    startY = params.y;
                    touchX = e.getRawX();
                    touchY = e.getRawY();
                    downTime = e.getEventTime();
                    dragging = false;
                    v.setAlpha(1f);
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - touchX;
                    float dy = e.getRawY() - touchY;
                    if (!dragging && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                        dragging = true;
                    }
                    if (dragging) {
                        params.x = startX + (int) dx;
                        params.y = startY + (int) dy;
                        clampToScreen();
                        windowManager.updateViewLayout(bubble, params);
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    v.setAlpha(0.8f);
                    if (dragging) {
                        snapToEdge();
                    } else if (e.getEventTime() - downTime >= longPress) {
                        toggleMute();
                    } else {
                        showVolumePanel();
                    }
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    v.setAlpha(0.8f);
                    if (dragging) {
                        snapToEdge();
                    }
                    return true;
            }
            return false;
        }
    }

    static void start(Context context) {
        Intent intent = new Intent(context, BubbleService.class);
        context.startForegroundService(intent);
    }

    /** The service runs in its own process, so it clears its own "enabled" flag. */
    static void stop(Context context) {
        context.startService(new Intent(context, BubbleService.class).setAction(ACTION_STOP));
    }

    static boolean isRunning(Context context) {
        ActivityManager am = context.getSystemService(ActivityManager.class);
        for (ActivityManager.RunningServiceInfo info : am.getRunningServices(50)) {
            if (info.service.getClassName().equals(BubbleService.class.getName())) {
                return true;
            }
        }
        return false;
    }
}
