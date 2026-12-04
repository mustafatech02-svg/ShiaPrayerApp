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
        for(String[] item:labels){String t=times.get(item[0]);if(t!=null&&!t.isEmpty())scheduleOne(c,item[0],item[1],"حان وقت "+item[1]+" • اللهم صل على محمد وآل محمد",t,false);}
    }
    static void scheduleOne(Context c,String key,String title,String message,String time,boolean tomorrow) {
        try {
            String[] p=time.split(":"); if(p.length!=2)return;
            LocalDate d=LocalDate.now().plusDays(tomorrow?1:0);
            LocalDateTime dt=d.atTime(Integer.parseInt(p[0]),Integer.parseInt(p[1]));
            if(!tomorrow && !dt.isAfter(LocalDateTime.now())) dt=dt.plusDays(1);
            long when=dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            Intent i=new Intent(c,PrayerAlarmReceiver.class).putExtra("key",key).putExtra("title",title).putExtra("message",message).putExtra("time",time);
            int id=key.hashCode();
            PendingIntent pi=PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
            if(Build.VERSION.SDK_INT>=23) {
                if(Build.VERSION.SDK_INT>=31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
                else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
            } else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);
        } catch(Exception ignored) {}
    }
    public static void cancelAll(Context c){
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        for(String key:keys){Intent i=new Intent(c,PrayerAlarmReceiver.class);PendingIntent pi=PendingIntent.getBroadcast(c,key.hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);am.cancel(pi);}
    }
}
