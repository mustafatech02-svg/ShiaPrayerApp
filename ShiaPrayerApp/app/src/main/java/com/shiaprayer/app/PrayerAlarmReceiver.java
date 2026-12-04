package com.shiaprayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.os.Build;
import android.app.Notification;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    public static final String CHANNEL = "noor_prayer_alerts";
    @Override public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        if (title == null) title = "حان وقت الصلاة";
        String message = intent.getStringExtra("message");
        if (message == null) message = "اللهم صل على محمد وآل محمد";
        NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel(CHANNEL,"تنبيهات الصلاة",NotificationManager.IMPORTANCE_HIGH));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentText(message).setAutoCancel(true);
        nm.notify((int)(System.currentTimeMillis()%Integer.MAX_VALUE),b.build());
        // Schedule the next day's occurrence for this prayer.
        String key=intent.getStringExtra("key");
        String time=intent.getStringExtra("time");
        if(key!=null && time!=null) PrayerAlarmScheduler.scheduleOne(context,key,title,message,time,true);
    }
}
