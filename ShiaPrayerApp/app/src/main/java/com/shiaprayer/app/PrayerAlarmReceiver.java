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
        if (intent.getBooleanExtra("pre_audio", false)) {
            android.content.SharedPreferences prefs=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
            String q=prefs.getString("quran_uri",null);
            if(q==null) return;
            String a=prefs.getString("adhan_uri",null);
            Intent audio=new Intent(context,PrayerAudioService.class).putExtra("quran_uri",q);
            if(a!=null) audio.putExtra("adhan_uri",a);
            if(Build.VERSION.SDK_INT>=26) context.startForegroundService(audio); else context.startService(audio);
            return;
        }
        boolean salawat=intent.getBooleanExtra("salawat",false);
        if(salawat) {
            android.content.SharedPreferences p=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
            if(p.getBoolean("audio_active",false)) return;
            if(p.getBoolean("quiet_hours",false)) {
                int hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
                if(hour>=22 || hour<6) return;
            }
        }
        String title = salawat ? "تذكير نور المؤمن" : intent.getStringExtra("title");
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
        // Start the selected adhan at the actual prayer time, separately from the pre-prayer Quran.
        if (!salawat) {
            String adhan=context.getSharedPreferences("settings",Context.MODE_PRIVATE).getString("adhan_uri",null);
            if (adhan!=null) {
                Intent audio=new Intent(context,PrayerAudioService.class).putExtra("adhan_uri",adhan);
                if (Build.VERSION.SDK_INT>=26) context.startForegroundService(audio); else context.startService(audio);
            }
        }
        // Schedule the next day's occurrence for this prayer.
        String key=intent.getStringExtra("key");
        String time=intent.getStringExtra("time");
        if(key!=null && time!=null) PrayerAlarmScheduler.scheduleNextDay(context,key,title,message,time);
    }
}
