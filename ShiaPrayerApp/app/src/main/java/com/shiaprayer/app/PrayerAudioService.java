package com.shiaprayer.app;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import java.io.IOException;

public class PrayerAudioService extends Service {
    private static final int NOTIFICATION_ID=7301;
    public static final String ACTION_STOP = "com.shiaprayer.app.STOP_AUDIO";
    private MediaPlayer player;
    private Uri adhanUri;
    private boolean playingQuran=false;

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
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
        String q=intent==null?null:intent.getStringExtra("quran_uri");
        String a=intent==null?null:intent.getStringExtra("adhan_uri");
        adhanUri=a==null?null:Uri.parse(a);
        Uri quranUri=q==null?null:Uri.parse(q);
        if(quranUri!=null) play(quranUri,true); else play(adhanUri,false);
        return START_NOT_STICKY;
    }

    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("noor_audio","تشغيل القرآن والأذان",NotificationManager.IMPORTANCE_LOW));
        }
    }

    private void play(Uri uri,boolean quran) {
        releasePlayer();
        if(uri==null) { stopForeground(true); stopSelf(); return; }
        playingQuran=quran;
        try {
            player=new MediaPlayer();
            player.setDataSource(this,uri);
            player.setOnPreparedListener(mp->mp.start());
            player.setOnCompletionListener(mp->{
                if(playingQuran && adhanUri!=null) play(adhanUri,false);
                else { releasePlayer(); stopForeground(true); stopSelf(); }
            });
            player.setOnErrorListener((mp,what,extra)->{
                if(playingQuran && adhanUri!=null) play(adhanUri,false);
                else { releasePlayer(); stopForeground(true); stopSelf(); }
                return true;
            });
            player.prepareAsync();
        } catch(Exception e) {
            releasePlayer();
            if(quran && adhanUri!=null) play(adhanUri,false);
            else { stopForeground(true); stopSelf(); }
        }
    }

    private void releasePlayer() {
        if(player!=null) { try{player.reset();}catch(Exception ignored){} try{player.release();}catch(Exception ignored){} player=null; }
    }
    @Override public void onDestroy(){releasePlayer();getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("audio_active",false).apply();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
