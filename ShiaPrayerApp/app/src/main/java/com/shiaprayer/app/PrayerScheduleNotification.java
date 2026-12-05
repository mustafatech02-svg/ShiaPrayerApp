package com.shiaprayer.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import java.util.Map;

public final class PrayerScheduleNotification {
    private static final int ID=7300;
    private static final String CHANNEL="noor_prayer_schedule";
    private PrayerScheduleNotification(){}

    public static void update(Context context,Map<String,String> times){
        if(!context.getSharedPreferences("settings",Context.MODE_PRIVATE).getBoolean("show_prayer_notification",true)){
            cancel(context);return;
        }
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(new NotificationChannel(CHANNEL,"مواقيت الصلاة",NotificationManager.IMPORTANCE_LOW));
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        String[] names={"الفجر","الظهر","العصر","المغرب","العشاء"};
        StringBuilder details=new StringBuilder();
        String compact="";
        for(int i=0;i<keys.length;i++){
            String time=times.get(keys[i]);
            if(time==null||time.isEmpty())continue;
            if(details.length()>0)details.append("  •  ");
            details.append(names[i]).append(": ").append(time);
            if(compact.isEmpty())compact=names[i]+" "+time;
        }
        if(details.length()==0)return;
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,CHANNEL):new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("مواقيت الصلاة • طريق المؤمن")
            .setContentText(compact)
            .setStyle(new Notification.BigTextStyle().bigText(details.toString()))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_SERVICE);
        manager.notify(ID,builder.build());
    }
    public static void cancel(Context context){
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.cancel(ID);
    }
}