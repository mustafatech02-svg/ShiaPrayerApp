package com.shiaprayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

public class PrayerBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String action=intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) &&
            !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action) &&
            !Intent.ACTION_TIME_CHANGED.equals(action) &&
            !Intent.ACTION_TIMEZONE_CHANGED.equals(action) &&
            !Intent.ACTION_DATE_CHANGED.equals(action)) return;
        SharedPreferences p=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
        if(Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            p.edit().putBoolean("audio_active",false).putBoolean("quran_pipeline_active",false).apply();
        }
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        Map<String,String> times=new HashMap<>();
        if(p.getBoolean("use_location_calc",false) && p.contains("latitude") && p.contains("longitude")) {
            times.putAll(PrayerTimesCalculator.applyOffsets(
                PrayerTimesCalculator.calculate(java.time.LocalDate.now(),
                    p.getFloat("latitude",0),p.getFloat("longitude",0),18.0,4.0,14.0),p));
            SharedPreferences.Editor editor=p.edit();
            for(String key:keys) editor.putString(key,times.get(key));
            editor.apply();
        } else {
            for(String key:keys) times.put(key,p.getString(key,""));
        }
        if(p.getBoolean("schedule_active",false)) PrayerAlarmScheduler.scheduleAll(context,times);
        else PrayerAlarmScheduler.cancelAll(context);
        PrayerTimesWidgetProvider.updateAll(context);
        PrayerAlarmScheduler.scheduleSalawat(context,p.getInt("salawat_interval",0));
        if(p.getBoolean("schedule_active",false) && p.getBoolean("show_prayer_notification",true)) PrayerScheduleNotification.update(context,times); else PrayerScheduleNotification.cancel(context);
    }
}
