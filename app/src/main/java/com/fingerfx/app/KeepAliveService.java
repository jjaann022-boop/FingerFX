package com.fingerfx.app;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/** Foreground service: keeps the process from being frozen or killed once the app is closed. */
public class KeepAliveService extends Service {
    static void start(Context c) {
        try { c.startForegroundService(new Intent(c, KeepAliveService.class)); }
        catch (RuntimeException e) { new Prefs(c).log("Keep-alive blocked: " + e.getClass().getSimpleName()); }
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("keep", "Background service", NotificationManager.IMPORTANCE_MIN));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "keep")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("FingerFX is active")
                .setContentText("Waiting for the next unlock")
                .setContentIntent(open)
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(1, n);
        } catch (RuntimeException e) {
            new Prefs(this).log("Keep-alive failed: " + e.getClass().getSimpleName());
            stopSelf();
        }
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
