package com.eios777.launcher;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.SharedPreferences;
import org.json.JSONObject;

public class NotificationCaptureService extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            Bundle e = sbn.getNotification().extras;
            JSONObject item = new JSONObject();
            CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
            item.put("title", title == null ? "" : title.toString());
            CharSequence body = e.getCharSequence(Notification.EXTRA_TEXT);
            item.put("body", body == null ? "" : body.toString());
            item.put("package", sbn.getPackageName());
            item.put("time", sbn.getPostTime());
            SharedPreferences p = getSharedPreferences("eios_notifications", MODE_PRIVATE);
            for (int i = 19; i > 0; i--) {
                String old = p.getString("n" + (i - 1), null);
                if (old != null) p.edit().putString("n" + i, old).apply();
            }
            p.edit().putString("n0", item.toString()).apply();
        } catch (Exception ignored) { }
    }
}
