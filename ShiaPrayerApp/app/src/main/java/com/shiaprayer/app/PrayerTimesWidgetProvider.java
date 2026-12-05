package com.shiaprayer.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.widget.RemoteViews;

public class PrayerTimesWidgetProvider extends AppWidgetProvider {
    private static final String[] KEYS={"fajr","dhuhr","asr","maghrib","isha"};
    private static final String[] NAMES={"الفجر","الظهر","العصر","المغرب","العشاء"};

    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        for(int id:ids) updateOne(context,manager,id);
    }

    public static void updateAll(Context context){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        ComponentName component=new ComponentName(context,PrayerTimesWidgetProvider.class);
        int[] ids=manager.getAppWidgetIds(component);
        for(int id:ids) updateOne(context,manager,id);
    }

    private static void updateOne(Context context,AppWidgetManager manager,int id){
        android.content.SharedPreferences prefs=context.getSharedPreferences("settings",Context.MODE_PRIVATE);
        RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.prayer_times_widget);
        int[] viewIds={R.id.widget_fajr,R.id.widget_dhuhr,R.id.widget_asr,R.id.widget_maghrib,R.id.widget_isha};
        for(int i=0;i<KEYS.length;i++){
            String time=prefs.getString(KEYS[i],"—");
            if(time==null||time.trim().isEmpty())time="—";
            views.setTextViewText(viewIds[i],NAMES[i]+"  •  "+time);
        }
        manager.updateAppWidget(id,views);
    }
}