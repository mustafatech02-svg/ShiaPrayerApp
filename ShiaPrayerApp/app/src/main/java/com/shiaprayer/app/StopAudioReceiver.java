package com.shiaprayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class StopAudioReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        context.stopService(new Intent(context, PrayerAudioService.class));
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit().putBoolean("audio_active", false).apply();
    }
}
