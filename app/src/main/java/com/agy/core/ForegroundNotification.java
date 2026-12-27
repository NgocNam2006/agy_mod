package com.agy.core;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;

import com.agy.BuildConfig;
import com.agy.ui.MainActivity;

/** Builds and updates the low-importance ongoing core notification with quick actions. */
public final class ForegroundNotification {

    public static final int NOTIFICATION_ID = 1001;
    public static final String CHANNEL_ID = "core_channel";

    private static final int REQ_OPEN = 10;
    private static final int REQ_RESTART = 11;
    private static final int REQ_LOGS = 12;
    private static final int REQ_CLEAR_CACHE = 13;

    private ForegroundNotification() {
    }

    public static void start(Service service) {
        NotificationManager manager =
                (NotificationManager) service.getSystemService(Service.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Core", NotificationManager.IMPORTANCE_LOW);
            manager.createNotificationChannel(channel);
        }
        Notification notification = build(service, "Core running (v" + BuildConfig.APP_VERSION_NAME + ")");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            service.startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            service.startForeground(NOTIFICATION_ID, notification);
        }
    }

    public static void update(Service service, String status) {
        NotificationManager manager =
                (NotificationManager) service.getSystemService(Service.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, build(service, status));
        }
    }

    private static int pendingFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.FLAG_UPDATE_CURRENT;
    }

    @SuppressWarnings("deprecation")
    private static Notification build(Service service, String status) {
        int icon = service.getResources().getIdentifier(
                "ic_notification", "drawable", service.getPackageName());
        if (icon == 0) {
            icon = android.R.drawable.stat_notify_sync;
        }
        int flags = pendingFlags();

        Intent openIntent = new Intent(service, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(service, REQ_OPEN, openIntent, flags);

        Intent restartIntent = new Intent(service, CoreServerService.class);
        restartIntent.setAction(CoreServerService.ACTION_RESTART_CORE);
        PendingIntent restartPi = PendingIntent.getService(service, REQ_RESTART, restartIntent, flags);

        Intent logsIntent = new Intent(service, MainActivity.class);
        logsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        logsIntent.putExtra(MainActivity.EXTRA_SHOW_LOGS, true);
        PendingIntent logsPi = PendingIntent.getActivity(service, REQ_LOGS, logsIntent, flags);

        Intent cacheIntent = new Intent(service, MainActivity.class);
        cacheIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        cacheIntent.putExtra(MainActivity.EXTRA_CLEAR_CACHE, true);
        PendingIntent cachePi = PendingIntent.getActivity(service, REQ_CLEAR_CACHE, cacheIntent, flags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(service, CHANNEL_ID)
                : new Notification.Builder(service);
        return builder
                .setContentTitle(BuildConfig.APP_NAME)
                .setContentText(status)
                .setSmallIcon(icon)
                .setContentIntent(openPi)
                .addAction(0, "Restart", restartPi)
                .addAction(0, "Logs", logsPi)
                .addAction(0, "Clear Cache", cachePi)
                .setOngoing(true)
                .build();
    }
}
