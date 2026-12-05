package com.shiaprayer.app;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class PrayerAudioService extends Service {
    private static final int NOTIFICATION_ID=7301;
    public static final String ACTION_STOP = "com.shiaprayer.app.STOP_AUDIO";
    private static final int STAGE_SINGLE=0, STAGE_INTRO=1, STAGE_QURAN=2, STAGE_CLOSING=3, STAGE_ADHAN=4, STAGE_WAITING=5;
    private MediaPlayer player;
    private TextToSpeech textToSpeech;
    private Uri adhanUri, quranUri, introUri, closingUri;
    private int stage=STAGE_SINGLE;
    private long prayerAtMillis=0L;
    private String prayerKey;
    private int quranStartSec=0;
    private int quranEndSec=0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable pendingAdhan=()->play(adhanUri,STAGE_ADHAN);
    private final Runnable segmentStop=()->advanceAfterQuran();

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
          .setContentText("الاستعاذة والتلاوة ثم الأذان")
          .addAction(android.R.drawable.ic_media_pause,"إيقاف الصوت",stopPending)
          .setOngoing(true);
        startForeground(NOTIFICATION_ID,nb.build());

        if(intent.getBooleanExtra("start_adhan_now",false)) {
            prayerKey=intent.getStringExtra("prayer_key");
            prayerAtMillis=intent.getLongExtra("prayer_at_millis",System.currentTimeMillis());
            if(stage==STAGE_WAITING) {
                handler.removeCallbacks(pendingAdhan);
                if(adhanUri==null) {
                    String savedAdhan=getSharedPreferences("settings",MODE_PRIVATE).getString("adhan_uri",null);
                    if(savedAdhan!=null) adhanUri=Uri.parse(savedAdhan);
                }
                play(adhanUri,STAGE_ADHAN);
            } else if(adhanUri==null && player==null) {
                String savedAdhan=getSharedPreferences("settings",MODE_PRIVATE).getString("adhan_uri",null);
                if(savedAdhan!=null) play(Uri.parse(savedAdhan),STAGE_ADHAN);
            }
            return START_NOT_STICKY;
        }

        getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("audio_active",true).apply();
        String single=intent.getStringExtra("single_audio_uri");
        String singleText=intent.getStringExtra("single_audio_text");
        String q=intent.getStringExtra("quran_uri");
        String a=intent.getStringExtra("adhan_uri");
        String intro=intent.getStringExtra("quran_intro_uri");
        String closing=intent.getStringExtra("quran_closing_uri");
        adhanUri=a==null?null:Uri.parse(a);
        quranUri=q==null?null:Uri.parse(q);
        getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("quran_pipeline_active",quranUri!=null).apply();
        introUri=intro==null?null:Uri.parse(intro);
        closingUri=closing==null?null:Uri.parse(closing);
        prayerAtMillis=intent.getLongExtra("prayer_at_millis",0L);
        prayerKey=intent.getStringExtra("prayer_key");
        quranStartSec=intent.getIntExtra("quran_start_sec",0);
        quranEndSec=intent.getIntExtra("quran_end_sec",0);
        if(single!=null) play(Uri.parse(single),STAGE_SINGLE);
        else if(singleText!=null && !singleText.trim().isEmpty()) speakText(singleText);
        else if(quranUri!=null) {
            if(introUri!=null) play(introUri,STAGE_INTRO);
            else play(quranUri,STAGE_QURAN);
        } else play(adhanUri,STAGE_ADHAN);
        return START_NOT_STICKY;
    }

    private void speakText(String text) {
        stage=STAGE_SINGLE;
        textToSpeech=new TextToSpeech(this,status->{
            if(textToSpeech==null) return;
            if(status!=TextToSpeech.SUCCESS) { finishPlayback(); return; }
            int language=textToSpeech.setLanguage(new Locale("ar"));
            if(language==TextToSpeech.LANG_MISSING_DATA || language==TextToSpeech.LANG_NOT_SUPPORTED) {
                finishPlayback();
                return;
            }
            textToSpeech.setSpeechRate(0.92f);
            textToSpeech.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String utteranceId) {}
                @Override public void onDone(String utteranceId) { handler.post(()->finishPlayback()); }
                @Override public void onError(String utteranceId) { handler.post(()->finishPlayback()); }
            });
            int result=textToSpeech.speak(text,TextToSpeech.QUEUE_FLUSH,null,"noor_salawat");
            if(result==TextToSpeech.ERROR) finishPlayback();
        });
    }

    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("noor_audio","تشغيل القرآن والأذان",NotificationManager.IMPORTANCE_LOW));
        }
    }

    private void continueToAdhan() {
        if(adhanUri==null) { finishPlayback(); return; }
        handler.removeCallbacks(pendingAdhan);
        handler.removeCallbacks(segmentStop);
        long wait=prayerAtMillis-System.currentTimeMillis();
        if(wait>0L) {
            stage=STAGE_WAITING;
            handler.postDelayed(pendingAdhan,wait);
        } else play(adhanUri,STAGE_ADHAN);
    }

    private void advanceAfterQuran() {
        if(closingUri!=null) play(closingUri,STAGE_CLOSING);
        else continueToAdhan();
    }

    private void play(Uri uri,int nextStage) {
        if(nextStage!=STAGE_QURAN) handler.removeCallbacks(segmentStop);
        releasePlayer();
        if(uri==null) { finishPlayback(); return; }
        stage=nextStage;
        try {
            player=new MediaPlayer();
            player.setWakeMode(this,android.os.PowerManager.PARTIAL_WAKE_LOCK);
            player.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(this,uri);
            player.setOnPreparedListener(mp->{
                if(stage==STAGE_QURAN && quranStartSec>0) mp.seekTo(quranStartSec*1000);
                mp.start();
                if(stage==STAGE_QURAN && quranEndSec>quranStartSec) {
                    handler.removeCallbacks(segmentStop);
                    handler.postDelayed(segmentStop,(long)(quranEndSec-quranStartSec)*1000L);
                }
                if(stage==STAGE_ADHAN && prayerKey!=null && prayerAtMillis>0L) {
                    String prayerDate=java.time.Instant.ofEpochMilli(prayerAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
                    getSharedPreferences("settings",MODE_PRIVATE).edit()
                        .putString("adhan_done_key",prayerKey).putString("adhan_done_date",prayerDate).apply();
                }
            });
            player.setOnCompletionListener(mp->{
                if(stage==STAGE_INTRO) play(quranUri,STAGE_QURAN);
                else if(stage==STAGE_QURAN) advanceAfterQuran();
                else if(stage==STAGE_CLOSING) continueToAdhan();
                else finishPlayback();
            });
            player.setOnErrorListener((mp,what,extra)->{
                if(stage==STAGE_INTRO) play(quranUri,STAGE_QURAN);
                else if(stage==STAGE_QURAN) advanceAfterQuran();
                else if(stage==STAGE_CLOSING) continueToAdhan();
                else finishPlayback();
                return true;
            });
            player.prepareAsync();
        } catch(Exception e) {
            releasePlayer();
            if(nextStage==STAGE_INTRO) play(quranUri,STAGE_QURAN);
            else if(nextStage==STAGE_QURAN) advanceAfterQuran();
            else if(nextStage==STAGE_CLOSING) continueToAdhan();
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
        if(textToSpeech!=null) { try{textToSpeech.stop();}catch(Exception ignored){} try{textToSpeech.shutdown();}catch(Exception ignored){} textToSpeech=null; }
        getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("audio_active",false).putBoolean("quran_pipeline_active",false).apply();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}