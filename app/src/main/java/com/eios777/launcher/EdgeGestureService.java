package com.eios777.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

public class EdgeGestureService extends Service {
    private static final String CHANNEL_ID = "dooomsday_edge_gesture";
    private static final int NOTIFICATION_ID = 777;
    private WindowManager windowManager;
    private View edgeZone;
    private float startY;
    private float startX;
    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NOTIFICATION_ID, buildNotification());
        addEdgeZone();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (edgeZone == null) addEdgeZone();
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "DOOOMSDAY top swipe", NotificationManager.IMPORTANCE_MIN);
            channel.setDescription("Keeps the optional top-edge gesture handle available");
            channel.setShowBadge(false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, PanelActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 778, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("DOOOMSDAY top gesture enabled")
                .setContentText("Swipe down from the thin strip below the status bar to open Control + Notifications")
                .setContentIntent(pending)
                .setOngoing(true)
                .setShowWhen(false)
                .build();
    }

    private void addEdgeZone() {
        try {
            if (Build.VERSION.SDK_INT < 23 || !android.provider.Settings.canDrawOverlays(this)) return;
            windowManager = (WindowManager)getSystemService(WINDOW_SERVICE);
            FrameLayout zone = new FrameLayout(this);
            zone.setBackgroundColor(Color.TRANSPARENT);

            TextView pill = new TextView(this);
            GradientDrawable shape = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xFF2588C8,0xFF6CE4FF,0xFF2588C8});
            shape.setCornerRadius(dp(8));
            pill.setBackground(shape);
            FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(70), dp(4), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            pp.topMargin = dp(5);
            zone.addView(pill, pp);

            zone.setOnTouchListener((v,event) -> {
                switch(event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startY = event.getRawY();
                        startX = event.getRawX();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float delta = event.getRawY() - startY;
                        if (delta > dp(10)) pill.setAlpha(Math.max(0.45f, 1f - delta / dp(450)));
                        return true;
                    case MotionEvent.ACTION_UP:
                        float dy = event.getRawY() - startY;
                        float dx = Math.abs(event.getRawX() - startX);
                        pill.setAlpha(1f);
                        if (dy > dp(48) && dx < getResources().getDisplayMetrics().widthPixels * 0.8f) {
                            Intent panel = new Intent(EdgeGestureService.this, PanelActivity.class);
                            panel.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            startActivity(panel);
                        }
                        return true;
                }
                return true;
            });

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, dp(18),
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            int statusBar = getResources().getIdentifier("status_bar_height","dimen","android");
            params.y = statusBar > 0 ? getResources().getDimensionPixelSize(statusBar) : dp(24);
            params.alpha = 1f;
            edgeZone = zone;
            windowManager.addView(edgeZone, params);
        } catch (Exception e) {
            edgeZone = null;
        }
    }

    @Override public void onDestroy() {
        if (windowManager != null && edgeZone != null) {
            try { windowManager.removeView(edgeZone); } catch (Exception ignored) { }
        }
        edgeZone = null;
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
