package com.shiaprayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.app.Notification;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    public static final String CHANNEL = "noor_prayer_alerts";
    @Override public void onReceive(Context context, Intent intent) {
        android.content.SharedPreferences prefs=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
        if(!intent.getBooleanExtra("salawat",false) && !prefs.getBoolean("schedule_active",false)) return;
        if (intent.getBooleanExtra("pre_audio", false)) {
            String prayerKey=intent.getStringExtra("key");
            String q=prayerKey==null?null:prefs.getString("quran_uri_"+prayerKey,null);
            if(q==null && prefs.getBoolean("random_quran_track",false)) {
                java.util.ArrayList<String> tracks=new java.util.ArrayList<>(prefs.getStringSet("quran_library",new java.util.HashSet<>()));
                if(!tracks.isEmpty()) q=tracks.get(new java.util.Random().nextInt(tracks.size()));
            }
            if(q==null) q=prefs.getString("quran_uri",null);
            if(q==null) return;
            String a=prefs.getString("adhan_uri",null);
            String selectedKey=prayerKey==null?"":prayerKey;
            Intent audio=new Intent(context,PrayerAudioService.class)
                    .putExtra("quran_uri",q)
                    .putExtra("quran_start_sec",prefs.getInt("quran_start_sec_"+selectedKey,0))
                    .putExtra("quran_end_sec",prefs.getInt("quran_end_sec_"+selectedKey,0))
                    .putExtra("quran_intro_uri",prefs.getString("quran_intro_uri",null))
                    .putExtra("quran_closing_uri",prefs.getString("quran_closing_uri",null))
                    .putExtra("prayer_at_millis",intent.getLongExtra("prayer_at_millis",0L))
                    .putExtra("prayer_key",prayerKey);
            if(a!=null) audio.putExtra("adhan_uri",a);
            if(Build.VERSION.SDK_INT>=26) context.startForegroundService(audio); else context.startService(audio);
            return;
        }
        boolean salawat=intent.getBooleanExtra("salawat",false);
        if(salawat) {
            if(prefs.getBoolean("audio_active",false)) return;
            if(prefs.getBoolean("quiet_hours",false)) {
                int hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
                if(hour>=22 || hour<6) return;
            }
        }
        String title = salawat ? "تذكير طريق المؤمن" : intent.getStringExtra("title");
        if (title == null) title = "حان وقت الصلاة";
        String message = intent.getStringExtra("message");
        if (message == null) message = salawat ? "هل صليت على محمد وآل محمد اليوم؟" : "اللهم صل على محمد وآل محمد";
        NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel(CHANNEL,"تنبيهات الصلاة",NotificationManager.IMPORTANCE_HIGH));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentText(message).setAutoCancel(true);
        nm.notify((int)(System.currentTimeMillis()%Integer.MAX_VALUE),b.build());
        if (salawat) {
            String voice=prefs.getString("salawat_uri",null);
            Intent audio=new Intent(context,PrayerAudioService.class);
            if(voice!=null) audio.putExtra("single_audio_uri",voice);
            else audio.putExtra("single_audio_text","هل صليت على محمد وآل محمد اليوم؟");
            if(Build.VERSION.SDK_INT>=26) context.startForegroundService(audio); else context.startService(audio);
        }
        if (!salawat) {
            String adhan=prefs.getString("adhan_uri",null);
            String prayerKey=intent.getStringExtra("key");
            boolean perPrayerQuran=prayerKey!=null && prefs.getString("quran_uri_"+prayerKey,null)!=null;
            boolean randomLibrary=prefs.getBoolean("random_quran_track",false) && !prefs.getStringSet("quran_library",new java.util.HashSet<>()).isEmpty();
            boolean quranSelected=prefs.getString("quran_uri",null)!=null || perPrayerQuran || randomLibrary;
            boolean pipelineActive=prefs.getBoolean("quran_pipeline_active",false);
            // The pre-prayer service owns the Quran-to-Adhan sequence; avoid a duplicate Adhan.
            String doneKey=prefs.getString("adhan_done_key","");
            String doneDate=prefs.getString("adhan_done_date","");
            String today=java.time.LocalDate.now().toString();
            boolean alreadyPlayed=doneKey.equals(intent.getStringExtra("key")) && today.equals(doneDate);
            if (adhan!=null && !alreadyPlayed) {
                Intent audio=new Intent(context,PrayerAudioService.class);
                if(quranSelected && pipelineActive) {
                    audio.putExtra("start_adhan_now",true)
                            .putExtra("prayer_key",prayerKey)
                            .putExtra("prayer_at_millis",System.currentTimeMillis());
                } else {
                    audio.putExtra("adhan_uri",adhan);
                }
                if (Build.VERSION.SDK_INT>=26) context.startForegroundService(audio); else context.startService(audio);
            }
        }
        String key=intent.getStringExtra("key");
        String time=intent.getStringExtra("time");
        if(key!=null && time!=null) PrayerAlarmScheduler.scheduleNextDay(context,key,title,message,time);
    }
}