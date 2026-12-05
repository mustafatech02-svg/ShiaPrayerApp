package com.shiaprayer.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.*;
import java.util.*;

public final class PrayerAlarmScheduler {
    private PrayerAlarmScheduler(){}
    public static void scheduleAll(Context c, Map<String,String> times) {
        String[][] labels={{"fajr","صلاة الفجر"},{"dhuhr","صلاة الظهر"},{"asr","صلاة العصر"},{"maghrib","صلاة المغرب"},{"isha","صلاة العشاء"}};
        for(String[] item:labels) {
            String t=times.get(item[0]);
            if(t!=null&&!t.isEmpty()) {
                scheduleOne(c,item[0],item[1],"حان وقت "+item[1]+" • اللهم صل على محمد وآل محمد",t,false);
                schedulePreAudio(c,item[0],item[1],t,LocalDate.now());
            }
        }
    }
    static void scheduleNextDay(Context c,String key,String title,String message,String time) {
        if(!c.getSharedPreferences("settings",Context.MODE_PRIVATE).getBoolean("schedule_active",false)) return;
        LocalDate tomorrow=LocalDate.now().plusDays(1);
        String nextTime=time;
        try {
            android.content.SharedPreferences p=c.getSharedPreferences("settings",Context.MODE_PRIVATE);
            if(p.getBoolean("use_location_calc",false) && p.contains("latitude") && p.contains("longitude")) {
                Map<String,String> next=PrayerTimesCalculator.calculate(tomorrow,
                    p.getFloat("latitude",0),p.getFloat("longitude",0),18.0,4.0,14.0);
                next=PrayerTimesCalculator.applyOffsets(next,p);
                if(next.get(key)!=null) nextTime=next.get(key);
            }
        } catch(Exception ignored) {}
        scheduleOne(c,key,title,message,nextTime,true);
        schedulePreAudio(c,key,title,nextTime,tomorrow);
    }
    static void scheduleOne(Context c,String key,String title,String message,String time,boolean tomorrow) {
        try {
            LocalDate d=LocalDate.now().plusDays(tomorrow?1:0);
            String[] p=time.split(":"); if(p.length!=2)return;
            LocalDateTime dt=d.atTime(Integer.parseInt(p[0]),Integer.parseInt(p[1]));
            if(!tomorrow && !dt.isAfter(LocalDateTime.now())) dt=dt.plusDays(1);
            Intent i=new Intent(c,PrayerAlarmReceiver.class).putExtra("key",key).putExtra("title",title).putExtra("message",message).putExtra("time",time);
            setAlarm(c,key.hashCode(),dt,i);
        } catch(Exception ignored) {}
    }
    private static void schedulePreAudio(Context c,String key,String title,String time,LocalDate date) {
        try {
            String[] p=time.split(":"); if(p.length!=2)return;
            int before=Math.max(1,c.getSharedPreferences("settings",Context.MODE_PRIVATE).getInt("quran_before_minutes",10));
            LocalDateTime prayerAt=date.atTime(Integer.parseInt(p[0]),Integer.parseInt(p[1]));
            LocalDateTime startAt=prayerAt.minusMinutes(before);
            if(!startAt.isAfter(LocalDateTime.now())) {
                if(date.equals(LocalDate.now())) {
                    prayerAt=prayerAt.plusDays(1);
                    startAt=prayerAt.minusMinutes(before);
                } else return;
            }
            long prayerMillis=prayerAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            Intent i=new Intent(c,PrayerAlarmReceiver.class).putExtra("pre_audio",true)
                    .putExtra("key",key).putExtra("title",title).putExtra("prayer_at_millis",prayerMillis);
            setAlarm(c,key.hashCode()+1000,startAt,i);
        } catch(Exception ignored) {}
    }
    private static void setAlarm(Context c,int id,LocalDateTime dt,Intent i) {
        long when=dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        PendingIntent pi=PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        if(Build.VERSION.SDK_INT>=23) {
            if(Build.VERSION.SDK_INT>=31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
        } else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);
    }
    public static void scheduleSalawat(Context c,int minutes) {
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        Intent i=new Intent(c,PrayerAlarmReceiver.class).putExtra("salawat",true);
        PendingIntent pi=PendingIntent.getBroadcast(c,8001,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if(minutes<=0) return;
        long interval=minutes*60L*1000L;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,android.os.SystemClock.elapsedRealtime()+interval,interval,pi);
    }

    public static void cancelAll(Context c) {
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        for(String key:keys) for(int id:new int[]{key.hashCode(),key.hashCode()+1000}) {
            Intent i=new Intent(c,PrayerAlarmReceiver.class);
            PendingIntent pi=PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            am.cancel(pi);
        }
    }
}