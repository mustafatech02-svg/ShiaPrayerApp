package com.shiaprayer.app;

import android.app.*;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.content.*;
import android.net.Uri;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int PICK_QURAN = 10, PICK_ADHAN = 11;
    private final String[] prayers = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private final String[] keys = {"fajr","sunrise","dhuhr","asr","maghrib","isha"};
    private EditText[] times = new EditText[6];
    private TextView quranName, adhanName, status;
    private EditText quranBeforeInput;
    private android.widget.Spinner salawatInterval;
    private CheckBox quietHoursCheck;
    private android.content.SharedPreferences prefs;
    private Uri quranUri, adhanUri;
    private MediaPlayer player;
    private int tasbihCount;
    private TextView tasbihLabel;
    private TextView clockView;
    private final android.os.Handler clockHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() { @Override public void run() { if(clockView!=null) clockView.setText(new java.text.SimpleDateFormat("hh:mm:ss a", new java.util.Locale("ar")).format(new java.util.Date())); clockHandler.postDelayed(this,1000); } };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        quranUri = uriOrNull(prefs.getString("quran_uri", null));
        adhanUri = uriOrNull(prefs.getString("adhan_uri", null));
        tasbihCount = prefs.getInt("tasbih_count", 0);
        buildUi();
        requestNotificationPermission();
    }

    @Override protected void onResume() {
        super.onResume();
        if(prefs!=null && android.os.Build.VERSION.SDK_INT>=31 && prefs.getBoolean("exact_alarm_setup_pending",false)) {
            android.app.AlarmManager am=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);
            if(am.canScheduleExactAlarms()) {
                Map<String,String> saved=new HashMap<>();
                for(String key:new String[]{"fajr","dhuhr","asr","maghrib","isha"}) saved.put(key,prefs.getString(key,""));
                PrayerAlarmScheduler.scheduleAll(this,saved);
                PrayerAlarmScheduler.scheduleSalawat(this,prefs.getInt("salawat_interval",0));
                prefs.edit().putBoolean("exact_alarm_setup_pending",false).apply();
            }
        }
    }

    private Uri uriOrNull(String s) { try { return s == null ? null : Uri.parse(s); } catch(Exception e){ return null; } }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        root.setBackgroundColor(0xFFF5F7F5);
        scroll.addView(root);

        TextView title = text("نور المؤمن", 30, 0xFF155C46);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView sub = text("رفيقك اليومي للصلاة والقرآن والذكر", 15, 0xFF52635B);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);
        clockView = text("", 25, 0xFF155C46);
        clockView.setGravity(Gravity.CENTER);
        root.addView(clockView);
        TextView dates = text("التاريخ الميلادي: " + java.time.LocalDate.now() + "\nالتاريخ الهجري: " + java.time.chrono.HijrahDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy",new java.util.Locale("ar"))), 14, 0xFF52635B);
        dates.setGravity(Gravity.CENTER);
        root.addView(dates);
        addSpace(root, 18);

        cardTitle(root, "مواقيت الصلاة");
        TextView note = text("يمكنك إدخال الأوقات يدوياً أو حسابها فلكياً من موقعك. الحساب تقريبي ويجب مطابقته مع جدول مكتب السيد السيستاني المحلي.", 14, 0xFF805A1B);
        root.addView(note);
        addSpace(root, 8);
        Button auto = button("حساب المواقيت تلقائياً من موقعي");
        auto.setOnClickListener(v -> calculateFromLocation());
        root.addView(auto);

        for (int i=0;i<6;i++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = text(prayers[i], 16, 0xFF25352E);
            row.addView(label, new LinearLayout.LayoutParams(0, dp(48), 1));
            EditText input = new EditText(this);
            input.setSingleLine(true);
            input.setHint("HH:MM");
            input.setText(prefs.getString(keys[i], ""));
            input.setInputType( android.text.InputType.TYPE_CLASS_DATETIME | android.text.InputType.TYPE_DATETIME_VARIATION_TIME);
            input.setEms(6);
            times[i] = input;
            row.addView(input);
            root.addView(row);
        }

        addSpace(root, 16);
        cardTitle(root, "صوت القرآن الكريم");
        quranName = text(fileLabel(quranUri, "لم يتم اختيار صوت القرآن"), 14, 0xFF52635B);
        root.addView(quranName);
        Button pickQ = button("اختيار / إضافة صوت القرآن");
        pickQ.setOnClickListener(v -> pickFile(PICK_QURAN));
        root.addView(pickQ);
        Button playQ = button("تشغيل / إيقاف القرآن للتجربة");
        playQ.setOnClickListener(v -> toggleAudio(quranUri, "القرآن"));
        root.addView(playQ);
        Button readQuran = button("فتح المصحف للقراءة");
        readQuran.setOnClickListener(v -> startActivity(new Intent(this, QuranReaderActivity.class)));
        root.addView(readQuran);

        addSpace(root, 14);
        cardTitle(root, "صوت الأذان");
        adhanName = text(fileLabel(adhanUri, "لم يتم اختيار صوت الأذان"), 14, 0xFF52635B);
        root.addView(adhanName);
        Button pickA = button("اختيار / إضافة صوت الأذان");
        pickA.setOnClickListener(v -> pickFile(PICK_ADHAN));
        root.addView(pickA);
        Button playA = button("تشغيل / إيقاف الأذان للتجربة");
        playA.setOnClickListener(v -> toggleAudio(adhanUri, "الأذان"));
        root.addView(playA);

        addSpace(root, 16);
        cardTitle(root, "الأذكار والتعقيبات");
        TextView adhkar = text("تسبيح الزهراء عليها السلام:\\nالله أكبر 34 مرة • الحمد لله 33 مرة • سبحان الله 33 مرة\\n\\nومن الذكر: اللهم صل على محمد وآل محمد.", 15, 0xFF25352E);
        root.addView(adhkar);
        tasbihLabel = text("عداد التسبيح: " + tasbihCount, 18, 0xFF155C46);
        root.addView(tasbihLabel);
        Button countButton = button("تسجيل تسبيحة");
        countButton.setOnClickListener(v -> {
            tasbihCount = (tasbihCount + 1) % 100;
            prefs.edit().putInt("tasbih_count",tasbihCount).apply();
            tasbihLabel.setText("عداد التسبيح: " + tasbihCount);
        });
        root.addView(countButton);
        Button resetButton = button("تصفير العداد");
        resetButton.setOnClickListener(v -> {
            tasbihCount=0;
            prefs.edit().putInt("tasbih_count",0).apply();
            tasbihLabel.setText("عداد التسبيح: 0");
        });
        root.addView(resetButton);

        addSpace(root, 16);
        cardTitle(root, "التذكير بالصلاة على محمد وآل محمد");
        TextView salawatInfo = text("اختر الفاصل الزمني للتذكير، أو أوقفه.", 14, 0xFF25352E);
        root.addView(salawatInfo);
        salawatInterval = new android.widget.Spinner(this);
        String[] intervalLabels={"متوقف","كل دقيقة","كل 5 دقائق","كل 10 دقائق","كل 15 دقيقة","كل 30 دقيقة","كل 60 دقيقة"};
        android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_item,intervalLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        salawatInterval.setAdapter(adapter);
        int savedInterval=prefs.getInt("salawat_interval",0);
        int[] choices={0,1,5,10,15,30,60};
        for(int i=0;i<choices.length;i++) if(choices[i]==savedInterval) salawatInterval.setSelection(i);
        root.addView(salawatInterval);
        quietHoursCheck = new CheckBox(this);
        quietHoursCheck.setText("إيقاف تذكيرات الصلاة أثناء الهدوء (10 مساءً إلى 6 صباحاً)");
        quietHoursCheck.setTextColor(0xFF25352E);
        quietHoursCheck.setChecked(prefs.getBoolean("quiet_hours",false));
        root.addView(quietHoursCheck);

        addSpace(root, 14);
        cardTitle(root, "التشغيل التلقائي");
        TextView beforeLabel = text("كم دقيقة قبل الصلاة يبدأ القرآن؟", 14, 0xFF25352E);
        root.addView(beforeLabel);
        quranBeforeInput = new EditText(this);
        quranBeforeInput.setSingleLine(true);
        quranBeforeInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        quranBeforeInput.setHint("10");
        quranBeforeInput.setText(String.valueOf(prefs.getInt("quran_before_minutes",10)));
        root.addView(quranBeforeInput);
        TextView qBefore = text("يبدأ ملف القرآن المختار قبل الصلاة بالمدة المحددة، ثم ينتقل إلى ملف الأذان بعد انتهاء التلاوة. يلزم اختيار الملفات والسماح بالتنبيهات.", 15, 0xFF25352E);
        root.addView(qBefore);
        status = text("لم يتم حفظ جدول الصلاة بعد.", 13, 0xFF52635B);
        root.addView(status);

        Button save = button("حفظ الإعدادات");
        save.setOnClickListener(v -> saveSettings());
        root.addView(save);
        Button schedule = button("تفعيل جدول التنبيهات");
        schedule.setOnClickListener(v -> {
            if (!saveSettings()) return;
            Map<String,String> scheduleTimes = new HashMap<>();
            for (int i=0;i<keys.length;i++) scheduleTimes.put(keys[i], times[i].getText().toString().trim());
            PrayerAlarmScheduler.scheduleAll(this, scheduleTimes);
            int[] choices={0,1,5,10,15,30,60};
            PrayerAlarmScheduler.scheduleSalawat(this,choices[salawatInterval.getSelectedItemPosition()]);
            status.setText("تم حفظ الأوقات وجدولة تنبيهات الصلاة. تأكد من السماح بالإشعارات والتنبيهات في إعدادات الجهاز.");
            Toast.makeText(this, "تمت جدولة تنبيهات الصلاة", Toast.LENGTH_LONG).show();
            if(android.os.Build.VERSION.SDK_INT>=31) {
                android.app.AlarmManager am=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);
                if(!am.canScheduleExactAlarms()) {
                    new AlertDialog.Builder(this).setTitle("السماح بالتنبيهات الدقيقة")
                        .setMessage("حتى تصل تنبيهات الصلاة بوقتها، افتح إعدادات المنبّهات واسمح لتطبيق نور المؤمن. إذا تخطيت ذلك قد تتأخر بعض التنبيهات.")
                        .setPositiveButton("فتح الإعدادات",(d,w)->{ prefs.edit().putBoolean("exact_alarm_setup_pending",true).apply(); startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))); })
                        .setNegativeButton("لاحقاً",null).show();
                }
            }
        });
        root.addView(schedule);

        addSpace(root, 16);
        TextView footer = text("نور المؤمن • إصدار تجريبي أولي\nتنبيه: هذه النسخة لا تحتوي بعد على مواقيت سيستاني تلقائية أو أذان مجدول بالخلفية.", 12, 0xFF78857E);
        root.addView(footer);
        setContentView(scroll);
        refreshLabels();
        clockHandler.post(clockTick);
    }


    private void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 202);
        }
    }

    private void calculateFromLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 201);
            return;
        }
        try {
            LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
            Location best=null;
            for(String provider:lm.getProviders(true)) {
                Location candidate=lm.getLastKnownLocation(provider);
                if(candidate!=null && (best==null || candidate.getTime()>best.getTime())) best=candidate;
            }
            if(best==null) {
                Toast.makeText(this,"لم يصل موقع GPS بعد. فعّل الموقع وحاول مرة أخرى خارج المبنى.",Toast.LENGTH_LONG).show();
                return;
            }
            prefs.edit().putFloat("latitude",(float)best.getLatitude()).putFloat("longitude",(float)best.getLongitude()).apply();
            Map<String,String> result=PrayerTimesCalculator.calculate(java.time.LocalDate.now(),
                    best.getLatitude(),best.getLongitude(),16.0,4.0,14.0);
            for(int i=0;i<keys.length;i++) times[i].setText(result.get(keys[i]));
            status.setText("حُسبت المواقيت فلكياً لموقعك. هذه طريقة جعفرية تقريبية وليست جدول مكتب السيد السيستاني الرسمي؛ طابقها مع التقويم المحلي.");
            Toast.makeText(this,"تم حساب المواقيت لموقعك",Toast.LENGTH_SHORT).show();
        } catch(SecurityException ex) {
            Toast.makeText(this,"لم يُسمح بالوصول إلى الموقع",Toast.LENGTH_LONG).show();
        } catch(Exception ex) {
            Toast.makeText(this,"تعذر حساب المواقيت حالياً",Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if(requestCode==201) { boolean ok=false; for(int g:grantResults) if(g==PackageManager.PERMISSION_GRANTED) ok=true; if(ok) calculateFromLocation(); }
    }

    private void toggleAudio(Uri uri, String label) {
        if (uri == null) {
            Toast.makeText(this, "اختر ملف " + label + " أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        if (player != null && player.isPlaying()) {
            stopAudio();
            return;
        }
        stopAudio();
        try {
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setOnPreparedListener(mp -> {
                mp.start();
                Toast.makeText(this, "يعمل الآن: " + label, Toast.LENGTH_SHORT).show();
            });
            player.setOnCompletionListener(mp -> stopAudio());
            player.setOnErrorListener((mp, what, extra) -> {
                stopAudio();
                Toast.makeText(this, "تعذر تشغيل هذا الملف الصوتي", Toast.LENGTH_LONG).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            stopAudio();
            Toast.makeText(this, "تعذر فتح الملف الصوتي", Toast.LENGTH_LONG).show();
        }
    }

    private void stopAudio() {
        if (player != null) {
            try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    @Override protected void onDestroy() {
        stopAudio();
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    private void pickFile(int code) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, code);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored) {}
        if (requestCode == PICK_QURAN) {
            quranUri = uri; prefs.edit().putString("quran_uri", uri.toString()).apply();
        } else if (requestCode == PICK_ADHAN) {
            adhanUri = uri; prefs.edit().putString("adhan_uri", uri.toString()).apply();
        }
        refreshLabels();
    }

    private void refreshLabels() {
        if (quranName != null) quranName.setText(fileLabel(quranUri, "لم يتم اختيار صوت القرآن"));
        if (adhanName != null) adhanName.setText(fileLabel(adhanUri, "لم يتم اختيار صوت الأذان"));
    }

    private String fileLabel(Uri uri, String fallback) {
        if (uri == null) return fallback;
        String name = null;
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (ix >= 0) name = c.getString(ix);
            }
        } catch(Exception ignored) {}
        return name == null ? "تم اختيار ملف صوتي" : name;
    }

    private boolean saveSettings() {
        SharedPreferences.Editor e = prefs.edit();
        for (int i=0;i<6;i++) {
            String value = times[i].getText().toString().trim();
            if (!value.isEmpty() && !value.matches("([01]?\\d|2[0-3]):[0-5]\\d")) {
                times[i].setError("اكتب الوقت بصيغة  HH:MM");
                return false;
            }
            e.putString(keys[i], value);
        }
        int before = 10;
        try { if(quranBeforeInput!=null && !quranBeforeInput.getText().toString().trim().isEmpty()) before=Integer.parseInt(quranBeforeInput.getText().toString().trim()); }
        catch(Exception ex) { if(quranBeforeInput!=null) quranBeforeInput.setError("اكتب رقماً صحيحاً"); return false; }
        if(before<0 || before>180) { quranBeforeInput.setError("اختر مدة من 0 إلى 180 دقيقة"); return false; }
        e.putInt("quran_before_minutes", before);
        int[] choices={0,1,5,10,15,30,60};
        if(salawatInterval!=null) e.putInt("salawat_interval",choices[salawatInterval.getSelectedItemPosition()]);
        if(quietHoursCheck!=null) e.putBoolean("quiet_hours",quietHoursCheck.isChecked());
        e.apply();
        status.setText("تم حفظ الإعدادات على هذا الهاتف.");
        Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show();
        return true;
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0, dp(5), 0, dp(5)); return t;
    }
    private void cardTitle(LinearLayout root, String s) {
        TextView t = text(s, 19, 0xFF155C46); t.setTypeface(null, 1); root.addView(t);
    }
    private Button button(String s) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF18765B));
        return b;
    }
    private void addSpace(LinearLayout l, int h) { View v = new View(this); l.addView(v, new LinearLayout.LayoutParams(1, dp(h))); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
