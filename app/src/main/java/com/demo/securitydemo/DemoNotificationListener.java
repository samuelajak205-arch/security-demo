package com.demo.securitydemo;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class DemoNotificationListener extends NotificationListenerService {
    public static volatile String lastNotification = "(none yet)";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        Bundle extras = sbn.getNotification().extras;
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        String pkg = sbn.getPackageName();
        lastNotification = pkg + " | " +
                (title != null ? title : "") + ": " +
                (text != null ? text : "");
    }
}
