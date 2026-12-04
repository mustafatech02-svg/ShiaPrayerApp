package com.shiaprayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

public class PrayerBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) &&
            !Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
        SharedPreferences p=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        Map<String,String> times=new HashMap<>();
        for(String key:keys) times.put(key,p.getString(key,""));
        PrayerAlarmScheduler.scheduleAll(context,times);
    }
}
