package com.shiaprayer.app;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;

public class PrayerAudioService extends Service {
    private static final int NOTIFICATION_ID=7301;
    public static final String ACTION_STOP = "com.shiaprayer.app.STOP_AUDIO";
    private MediaPlayer player;
    private Uri adhanUri;
    private boolean playingQuran=false;
    private long prayerAtMillis=0L;
    private String prayerKey;
    private int quranStartSec=0;
    private int quranEndSec=0;
    private final Runnable segmentStop=()->continueToAdhan();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable pendingAdhan=()->play(adhanUri,false);

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent==null) { stopSelf(); return START_NOT_STICKY; }
        createChannel();
        Notification.Builder nb=Build.VERSION.SDK_INT>=26
                ? new Notification.Builder(this,"noor_audio")
                : new Notification.Builder(this);
        Intent stopIntent=new Intent(this,StopAudioReceiver.class).setAction(ACTION_STOP);
        PendingIntent stopPending=PendingIntent.getBroadcast(this,7302,stopIntent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        nb.setSmallIcon(android.R.drawable.ic_media_play)
          .setContentTitle("طريق المؤمن")
          .setContentText("تشغيل تلاوة القرآن ثم الأذان")
          .addAction(android.R.drawable.ic_media_pause,"إيقاف الصوت",stopPending)
          .setOngoing(true);
        startForeground(NOTIFICATION_ID,nb.build());

        getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("audio_active",true).apply();
        String single=intent.getStringExtra("single_audio_uri");
        String q=intent.getStringExtra("quran_uri");
        String a=intent.getStringExtra("adhan_uri");
        adhanUri=a==null?null:Uri.parse(a);
        prayerAtMillis=intent.getLongExtra("prayer_at_millis",0L);
        prayerKey=intent.getStringExtra("prayer_key");
        quranStartSec=intent.getIntExtra("quran_start_sec",0);
        quranEndSec=intent.getIntExtra("quran_end_sec",0);
        Uri quranUri=q==null?null:Uri.parse(q);
        if(single!=null) play(Uri.parse(single),false);
        else if(quranUri!=null) play(quranUri,true); else play(adhanUri,false);
        return START_NOT_STICKY;
    }

    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("noor_audio","تشغيل القرآن والأذان",NotificationManager.IMPORTANCE_LOW));
        }
    }

    private void continueToAdhan() {
        if(adhanUri==null) { finishPlayback(); return; }
        // Start Adhan immediately when the selected pre-prayer recitation ends.
        handler.removeCallbacks(pendingAdhan);
        handler.removeCallbacks(segmentStop);
        play(adhanUri,false);
    }

    private void play(Uri uri,boolean quran) {
        releasePlayer();
        if(uri==null) { finishPlayback(); return; }
        playingQuran=quran;
        try {
            player=new MediaPlayer();
            player.setDataSource(this,uri);
            player.setOnPreparedListener(mp->{
                if(quran && quranStartSec>0) mp.seekTo(quranStartSec*1000);
                mp.start();
                if(quran && quranEndSec>quranStartSec) {
                    handler.removeCallbacks(segmentStop);
                    handler.postDelayed(segmentStop,(long)(quranEndSec-quranStartSec)*1000L);
                }
                if(!quran && prayerKey!=null && prayerAtMillis>0L) {
                    String prayerDate=java.time.Instant.ofEpochMilli(prayerAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
                    getSharedPreferences("settings",MODE_PRIVATE).edit()
                        .putString("adhan_done_key",prayerKey).putString("adhan_done_date",prayerDate).apply();
                }
            });
            player.setOnCompletionListener(mp->{
                if(playingQuran) continueToAdhan();
                else finishPlayback();
            });
            player.setOnErrorListener((mp,what,extra)->{
                if(playingQuran) continueToAdhan();
                else finishPlayback();
                return true;
            });
            player.prepareAsync();
        } catch(Exception e) {
            releasePlayer();
            if(quran) continueToAdhan();
            else finishPlayback();
        }
    }

    private void finishPlayback() {
        handler.removeCallbacks(pendingAdhan);
        handler.removeCallbacks(segmentStop);
        releasePlayer();
        stopForeground(true);
        stopSelf();
    }
    private void releasePlayer() {
        if(player!=null) { try{player.reset();}catch(Exception ignored){} try{player.release();}catch(Exception ignored){} player=null; }
    }
    @Override public void onDestroy(){
        handler.removeCallbacks(pendingAdhan);
        handler.removeCallbacks(segmentStop);
        releasePlayer();
        getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("audio_active",false).apply();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}