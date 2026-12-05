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
    private static final int PICK_QURAN = 10, PICK_ADHAN = 11, PICK_SALAWAT = 12, PICK_INTRO = 13, PICK_CLOSING = 14;
    private final String[] prayers = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private final String[] keys = {"fajr","sunrise","dhuhr","asr","maghrib","isha"};
    private EditText[] times = new EditText[6];
    private TextView quranName, adhanName, salawatName, status;
    private EditText quranBeforeInput;
    private android.widget.Spinner salawatInterval;
    private CheckBox quietHoursCheck, randomQuranCheck, showPrayerNotificationCheck;
    private android.content.SharedPreferences prefs;
    private Uri quranUri, adhanUri, salawatUri;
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
        salawatUri = uriOrNull(prefs.getString("salawat_uri", null));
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
                PrayerAlarmScheduler.cancelAll(this);
                PrayerAlarmScheduler.scheduleAll(this,saved);
                PrayerAlarmScheduler.scheduleSalawat(this,prefs.getInt("salawat_interval",0));
                if(prefs.getBoolean("show_prayer_notification",true))PrayerScheduleNotification.update(this,saved);else PrayerScheduleNotification.cancel(this);
                prefs.edit().putBoolean("schedule_active",true).putBoolean("exact_alarm_setup_pending",false).apply();
            }
        }
    }

    private Uri uriOrNull(String s) { try { return s == null ? null : Uri.parse(s); } catch(Exception e){ return null; } }

    private void buildUi() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(0xFFF1F7FC);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); root.setPadding(dp(16),dp(16),dp(16),dp(28)); scroll.addView(root);
        LinearLayout hero=new LinearLayout(this); hero.setGravity(Gravity.CENTER_VERTICAL); hero.setPadding(dp(18),dp(18),dp(18),dp(18));
        android.graphics.drawable.GradientDrawable hb=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xFF164A78,0xFF347FB5}); hb.setCornerRadius(dp(24)); hero.setBackground(hb);
        ImageView logo=new ImageView(this); logo.setImageResource(R.drawable.noor_logo); logo.setScaleType(ImageView.ScaleType.FIT_CENTER); hero.addView(logo,new LinearLayout.LayoutParams(dp(82),dp(82)));
        LinearLayout brand=new LinearLayout(this); brand.setOrientation(1); brand.setPadding(dp(12),0,0,0);
        TextView name=text("طريق المؤمن",28,0xFFFFFFFF); name.setTypeface(null,1); brand.addView(name);
        brand.addView(text("رفيقك اليومي للصلاة والقرآن والذكر",12,0xFFEAF5FF)); hero.addView(brand,new LinearLayout.LayoutParams(0,-2,1)); root.addView(hero);
        addSpace(root,14);
        LinearLayout date=card(); date.setOrientation(1);
        date.addView(text("السلام عليك يا صاحب الزمان",16,0xFF245F8F));
        date.addView(text(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy",new java.util.Locale("ar")))+"  •  "+java.time.chrono.HijrahDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy",new java.util.Locale("ar"))),12,0xFF70879A));
        date.addView(text("قد يختلف التاريخ الهجري حسب ثبوت الهلال والإعلان الشرعي.",10,0xFF8499AA));
        clockView=text("",25,0xFF245F8F); clockView.setTypeface(null,1); date.addView(clockView); root.addView(date);
        addSpace(root,14);
        LinearLayout prayersCard=card(); prayersCard.setOrientation(1);
        LinearLayout titleRow=new LinearLayout(this); titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView pt=text("مواقيت الصلاة",20,0xFF245F8F); pt.setTypeface(null,1); titleRow.addView(pt,new LinearLayout.LayoutParams(0,-2,1));
        TextView edit=text("تعديل الأوقات ✎",12,0xFF4A91C5); edit.setOnClickListener(v->editPrayerTimes()); titleRow.addView(edit); prayersCard.addView(titleRow);
        prayersCard.addView(text("المدينة: "+prefs.getString("city_name","لم تُحدد بعد")+"  •  المواقيت المحفوظة على جهازك",12,0xFF8499AA));
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); LinearLayout row=new LinearLayout(this);
        for(int i=0;i<6;i++){ LinearLayout tile=new LinearLayout(this); tile.setOrientation(1); tile.setGravity(Gravity.CENTER); tile.setPadding(dp(10),dp(10),dp(10),dp(10));
            android.graphics.drawable.GradientDrawable tb=new android.graphics.drawable.GradientDrawable(); tb.setColor(0xFFF3F9FE);tb.setCornerRadius(dp(15));tb.setStroke(dp(1),0xFFD8E8F4);tile.setBackground(tb);
            TextView pn=text(prayers[i],13,0xFF637D91);pn.setGravity(Gravity.CENTER);tile.addView(pn);
            TextView tm=text(prefs.getString(keys[i],"—").isEmpty()?"—":prefs.getString(keys[i],"—"),18,0xFF245F8F);tm.setTypeface(null,1);tm.setGravity(Gravity.CENTER);tile.addView(tm);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(92),dp(76));lp.setMargins(0,0,dp(8),0);row.addView(tile,lp);tile.setOnClickListener(v->editPrayerTimes());}
        hs.addView(row); prayersCard.addView(hs);
        TextView caution=text("الحساب الفلكي تقريبي وليس جدولاً رسمياً لمكتب السيد السيستاني.",11,0xFF397BAE);prayersCard.addView(caution);
        Button loc=button("⌖  حساب تقريبي من موقعي");loc.setOnClickListener(v->calculateFromLocation());prayersCard.addView(loc);Button city=button("اختيار المدينة يدوياً");city.setOnClickListener(v->chooseCityDialog());prayersCard.addView(city);root.addView(prayersCard);
        addSpace(root,14);
        LinearLayout quick=card();quick.setOrientation(1);TextView qt=text("خدمات طريق المؤمن",19,0xFF245F8F);qt.setTypeface(null,1);quick.addView(qt);
        LinearLayout r1=new LinearLayout(this);Button q=button("القرآن الكريم");q.setOnClickListener(v->startActivity(new Intent(this,QuranReaderActivity.class)));
        Button tas=button("تسبيح الزهراء");tas.setOnClickListener(v->tasbihDialog());r1.addView(q,new LinearLayout.LayoutParams(0,dp(52),1));r1.addView(tas,new LinearLayout.LayoutParams(0,dp(52),1));quick.addView(r1);
        LinearLayout r2=new LinearLayout(this);Button aq=button("صوت القرآن");aq.setOnClickListener(v->audioDialog(false));Button aa=button("صوت الأذان");aa.setOnClickListener(v->audioDialog(true));r2.addView(aq,new LinearLayout.LayoutParams(0,dp(52),1));r2.addView(aa,new LinearLayout.LayoutParams(0,dp(52),1));quick.addView(r2);root.addView(quick);
        addSpace(root,14);
        LinearLayout dhikr=card();dhikr.setOrientation(1);TextView dt=text("الذكر والتذكير",19,0xFF245F8F);dt.setTypeface(null,1);dhikr.addView(dt);
        TextView sal=text("اللهم صلِّ على محمد وآل محمد",21,0xFF4A91C5);sal.setGravity(Gravity.CENTER);dhikr.addView(sal);
        Button rem=button("إعداد التذكير");rem.setOnClickListener(v->reminderDialog());dhikr.addView(rem);root.addView(dhikr);
        addSpace(root,14);
        LinearLayout auto=card();auto.setOrientation(1);TextView at=text("القرآن قبل الأذان والتنبيهات",18,0xFF245F8F);at.setTypeface(null,1);auto.addView(at);
        auto.addView(text("عدد الدقائق التي يبدأ فيها القرآن قبل الصلاة",12,0xFF70879A));
        randomQuranCheck=new CheckBox(this);randomQuranCheck.setText("اختيار ملف تلاوة عشوائي من مكتبتي عند كل صلاة");randomQuranCheck.setChecked(prefs.getBoolean("random_quran_track",false));auto.addView(randomQuranCheck);
        showPrayerNotificationCheck=new CheckBox(this);showPrayerNotificationCheck.setText("إظهار مواقيت الصلاة بشكل دائم في شريط الإشعارات");showPrayerNotificationCheck.setChecked(prefs.getBoolean("show_prayer_notification",true));auto.addView(showPrayerNotificationCheck);
        quranBeforeInput=new EditText(this);quranBeforeInput.setSingleLine(true);quranBeforeInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);quranBeforeInput.setText(String.valueOf(prefs.getInt("quran_before_minutes",10)));auto.addView(quranBeforeInput);
        status=text(prefs.getBoolean("schedule_active",false)?"جدول الصلاة مفعّل على هذا الجهاز.":"احفظ مواقيت الصلاة ثم فعّل التنبيهات.",12,0xFF70879A);auto.addView(status);
        Button enable=button("حفظ وتفعيل جدول الصلاة");enable.setOnClickListener(v->activateSchedule());auto.addView(enable);
        Button disable=button("إيقاف تنبيهات الصلاة");disable.setOnClickListener(v->disableSchedule());auto.addView(disable);root.addView(auto);
        addSpace(root,14);
        LinearLayout culture=card();culture.setOrientation(1);
        TextView ct=text("ثقافة ونور",19,0xFF245F8F);ct.setTypeface(null,1);culture.addView(ct);
        culture.addView(text("حِكم من تراث أمير المؤمنين، وخواطر وأدب مختار",12,0xFF70879A));
        Button wisdom=button("من نور الحكمة والأدب");wisdom.setOnClickListener(v->startActivity(new Intent(this,NoorWisdomActivity.class)));culture.addView(wisdom);
        root.addView(culture);
        addSpace(root,14);
        LinearLayout library=card();library.setOrientation(1);
        TextView lt=text("المكتبة الدينية والزيارات",19,0xFF245F8F);lt.setTypeface(null,1);library.addView(lt);
        library.addView(text("القرآن الكريم • نهج البلاغة • مفاتيح الجنان • مصادر موثقة",12,0xFF70879A));
        Button lib=button("فتح مكتبة الكتب والأدعية والزيارات");lib.setOnClickListener(v->startActivity(new Intent(this,ReligiousLibraryActivity.class)));library.addView(lib);root.addView(library);
        addSpace(root,8);
        Button advanced=button("⚙ الإعدادات المتقدمة");advanced.setOnClickListener(v->advancedSettingsDialog());root.addView(advanced);
        addSpace(root,14);TextView footer=text("طريق المؤمن • تقبّل الله طاعاتكم",12,0xFF8499AA);footer.setGravity(Gravity.CENTER);root.addView(footer);
        setContentView(scroll);clockHandler.removeCallbacks(clockTick);clockHandler.post(clockTick);PrayerTimesWidgetProvider.updateAll(this);
    }
    private void advancedSettingsDialog(){
        String[] options={"ضبط أوقات الصلاة يدوياً","إعداد القرآن قبل الأذان","اختيار صوت القرآن","اختيار صوت الأذان","التذكير الصوتي بالصلاة على محمد وآل محمد","إدارة المكتبة الدينية","تخصيص تلاوة لكل صلاة","واجهة مواقيت الصلاة على الشاشة","اختيار ملف الاستعاذة والبسملة","اختيار ملف صدق الله العلي العظيم","إيقاف ملف الاستعاذة والبسملة","إيقاف ملف صدق الله العلي العظيم","إعداد تشغيل الصوت بالخلفية","معايرة المواقيت بالدقائق"};
        new AlertDialog.Builder(this).setTitle("الإعدادات المتقدمة").setItems(options,(d,which)->{
            switch(which){
                case 0: editPrayerTimes(); break;
                case 1: new AlertDialog.Builder(this).setTitle("القرآن قبل الأذان").setMessage("حدد عدد الدقائق في خانة إعداد القرآن قبل الأذان على الشاشة الرئيسية، ثم اضغط حفظ وتفعيل جدول الصلاة.").setPositiveButton("حسناً",null).show(); break;
                case 2: pickFile(PICK_QURAN); break;
                case 3: pickFile(PICK_ADHAN); break;
                case 4: reminderDialog(); break;
                case 5: startActivity(new Intent(this,ReligiousLibraryActivity.class)); break;
                case 6: configurePrayerQuranDialog(); break;
                case 7: new AlertDialog.Builder(this).setTitle("واجهة مواقيت الصلاة").setMessage("لإظهار المواقيت على الشاشة الرئيسية: اضغط مطولاً على مساحة فارغة في شاشة الهاتف، اختر الأدوات (Widgets)، ثم اختر «طريق المؤمن» واسحب واجهة المواقيت إلى الشاشة. لإخفائها احذف الأداة من الشاشة الرئيسية.").setPositiveButton("حسناً",null).show(); break;
                case 8: pickFile(PICK_INTRO); break;
                case 9: pickFile(PICK_CLOSING); break;
                case 10: prefs.edit().remove("quran_intro_uri").apply();Toast.makeText(this,"تم إيقاف ملف الاستعاذة والبسملة",Toast.LENGTH_SHORT).show();break;
                case 11: prefs.edit().remove("quran_closing_uri").apply();Toast.makeText(this,"تم إيقاف ملف صدق الله العلي العظيم",Toast.LENGTH_SHORT).show();break;
                case 12: new AlertDialog.Builder(this).setTitle("السماح بالتشغيل بالخلفية").setMessage("حتى تستمر تلاوة القرآن والأذان عند إغلاق الشاشة، افتح معلومات التطبيق من إعدادات الهاتف، ثم البطارية، واختر «غير مقيّد» أو «السماح بالنشاط في الخلفية» إذا كان الخيار متاحاً. أبقِ إشعارات التطبيق والتنبيهات الدقيقة مفعّلة. تختلف أسماء الخيارات حسب نوع الهاتف، وقد تقيّد بعض الأجهزة التشغيل رغم ذلك.").setPositiveButton("حسناً",null).show();break;
                case 13: prayerTimeOffsetsDialog(); break;
            }
        }).setNegativeButton("إغلاق",null).show();
    }

    private void prayerTimeOffsetsDialog(){
        String[] names={"الفجر","الشروق","الظهر","العصر","المغرب","العشاء"};
        String[] keys={"fajr","sunrise","dhuhr","asr","maghrib","isha"};
        EditText[] fields=new EditText[keys.length];
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16),0,dp(16),0);
        TextView note=text("أدخل فرق الدقائق الموجب أو السالب بعد مقارنة الحساب الفلكي بجدول مدينتك الرسمي. النطاق من -60 إلى +60 دقيقة. هذا تصحيح محلي ولا يحوّل الحساب إلى جدول رسمي.",12,0xFF70879A);
        box.addView(note);
        for(int i=0;i<keys.length;i++){
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label=text(names[i],14,0xFF245F8F);
            row.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
            EditText value=new EditText(this);
            value.setSingleLine(true);
            value.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
            value.setHint("0");
            value.setText(String.valueOf(prefs.getInt("offset_"+keys[i],0)));
            row.addView(value,new LinearLayout.LayoutParams(dp(100),dp(48)));
            fields[i]=value;
            box.addView(row);
        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("معايرة المواقيت بالدقائق").setView(box)
            .setPositiveButton("حفظ التصحيح",null).setNegativeButton("إلغاء",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button->{
            int[] offsets=new int[keys.length];
            try{
                for(int i=0;i<keys.length;i++){
                    String raw=fields[i].getText().toString().trim();
                    offsets[i]=raw.isEmpty()?0:Integer.parseInt(raw);
                    if(offsets[i]<-60 || offsets[i]>60){fields[i].setError("من -60 إلى +60");return;}
                }
            }catch(Exception ex){Toast.makeText(this,"أدخل أرقام دقائق صحيحة",Toast.LENGTH_SHORT).show();return;}
            SharedPreferences.Editor editor=prefs.edit();
            for(int i=0;i<keys.length;i++)editor.putInt("offset_"+keys[i],offsets[i]);
            editor.apply();
            if(prefs.getBoolean("use_location_calc",false) && prefs.contains("latitude") && prefs.contains("longitude")){
                Map<String,String> calculated=PrayerTimesCalculator.calculate(java.time.LocalDate.now(),
                    prefs.getFloat("latitude",0),prefs.getFloat("longitude",0),18.0,4.0,14.0);
                calculated=PrayerTimesCalculator.applyOffsets(calculated,prefs);
                SharedPreferences.Editor timesEditor=prefs.edit();
                for(String key:keys)timesEditor.putString(key,calculated.get(key));
                timesEditor.apply();
                if(prefs.getBoolean("schedule_active",false))refreshActiveSchedule();
            } else {
                Toast.makeText(this,"تم حفظ التصحيح للحساب الفلكي القادم؛ المواقيت اليدوية لم تتغير.",Toast.LENGTH_LONG).show();
            }
            PrayerTimesWidgetProvider.updateAll(this);
            buildUi();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void configurePrayerQuranDialog(){
        String[] names={"الفجر","الظهر","العصر","المغرب","العشاء"};
        String[] keys={"fajr","dhuhr","asr","maghrib","isha"};
        new AlertDialog.Builder(this).setTitle("اختر الصلاة لتخصيص تلاوتها").setItems(names,(d,which)->{
            java.util.ArrayList<String> tracks=new java.util.ArrayList<>(prefs.getStringSet("quran_library",new java.util.HashSet<>()));
            if(tracks.isEmpty()){
                new AlertDialog.Builder(this).setMessage("أضف ملفات القرآن أولاً من زر صوت القرآن.").setPositiveButton("حسناً",null).show();
                return;
            }
            String[] labels=new String[tracks.size()+1];
            labels[0]="استخدم التلاوة الافتراضية";
            for(int i=0;i<tracks.size();i++) labels[i+1]=fileLabel(Uri.parse(tracks.get(i)),"ملف تلاوة "+(i+1));
            String prefKey="quran_uri_"+keys[which];
            String selected=prefs.getString(prefKey,null);
            int checked=0;
            if(selected!=null){int idx=tracks.indexOf(selected);if(idx>=0)checked=idx+1;}
            final int prayerIndex=which;
            new AlertDialog.Builder(this).setTitle("تلاوة صلاة "+names[which]).setSingleChoiceItems(labels,checked,(dialog,index)->{
                SharedPreferences.Editor e=prefs.edit();
                if(index==0){
                    e.remove(prefKey).remove("quran_start_sec_"+keys[prayerIndex]).remove("quran_end_sec_"+keys[prayerIndex]).apply();
                    dialog.dismiss();
                    Toast.makeText(this,"تم استخدام التلاوة الافتراضية",Toast.LENGTH_SHORT).show();
                } else {
                    e.putString(prefKey,tracks.get(index-1)).apply();
                    dialog.dismiss();
                    configurePrayerQuranSegment(names[prayerIndex],keys[prayerIndex]);
                }
            }).setNegativeButton("إلغاء",null).show();
        }).setNegativeButton("إغلاق",null).show();
    }

    private void configurePrayerQuranSegment(String prayerName,String key){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),0,dp(16),0);
        box.addView(text("اختياري: حدد بداية ونهاية مقطع التلاوة بالثواني. اتركهما صفراً لتشغيل الملف كاملاً.",12,0xFF70879A));
        EditText start=new EditText(this);start.setSingleLine(true);start.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);start.setHint("بداية المقطع بالثواني");start.setText(String.valueOf(prefs.getInt("quran_start_sec_"+key,0)));box.addView(start);
        EditText end=new EditText(this);end.setSingleLine(true);end.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);end.setHint("نهاية المقطع بالثواني");end.setText(String.valueOf(prefs.getInt("quran_end_sec_"+key,0)));box.addView(end);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("مقطع تلاوة صلاة "+prayerName).setView(box)
            .setPositiveButton("حفظ المقطع",null)
            .setNeutralButton("تشغيل الملف كاملاً",(d,w)->prefs.edit().putInt("quran_start_sec_"+key,0).putInt("quran_end_sec_"+key,0).apply())
            .setNegativeButton("إلغاء",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button->{
            try{
                int a=Integer.parseInt(start.getText().toString().trim()),b=Integer.parseInt(end.getText().toString().trim());
                if(a<0||b<0||(b>0&&b<=a)){end.setError("النهاية يجب أن تكون أكبر من البداية");return;}
                prefs.edit().putInt("quran_start_sec_"+key,a).putInt("quran_end_sec_"+key,b).apply();
                Toast.makeText(this,"تم حفظ مقطع التلاوة",Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }catch(Exception ex){Toast.makeText(this,"أدخل أرقاماً صحيحة",Toast.LENGTH_SHORT).show();}
        }));
        dialog.show();
    }

    private LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setPadding(dp(16),dp(14),dp(16),dp(14));android.graphics.drawable.GradientDrawable b=new android.graphics.drawable.GradientDrawable();b.setColor(0xFFFFFFFF);b.setCornerRadius(dp(20));b.setStroke(dp(1),0xFFD8E8F4);c.setBackground(b);c.setElevation(dp(2));return c;}
    private void editPrayerTimes(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),0,dp(16),0);
        for(int i=0;i<6;i++){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=text(prayers[i],14,0xFF245F8F);row.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
            EditText field=new EditText(this);field.setSingleLine(true);field.setHint("HH:MM");
            field.setInputType(android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_TIME);
            field.setText(prefs.getString(keys[i],""));times[i]=field;
            row.addView(field,new LinearLayout.LayoutParams(dp(110),dp(48)));box.addView(row);
        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("مواقيت الصلاة").setView(box)
            .setPositiveButton("حفظ",null).setNegativeButton("إلغاء",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button->{
            SharedPreferences.Editor editor=prefs.edit();
            for(int i=0;i<6;i++){
                String value=times[i].getText().toString().trim();
                if(i==1 && value.isEmpty()){editor.putString(keys[i],"");continue;}
                if(!value.matches("([01]?\\d|2[0-3]):[0-5]\\d")){times[i].setError("اكتب الوقت بصيغة HH:MM");return;}
                editor.putString(keys[i],value);
            }
            editor.putBoolean("use_location_calc",false).putString("city_name","إعداد يدوي");
            editor.apply();
            PrayerTimesWidgetProvider.updateAll(this);
            if(prefs.getBoolean("schedule_active",false))refreshActiveSchedule();
            buildUi();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void tasbihDialog(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);TextView count=text("عداد التسبيح: "+tasbihCount,22,0xFF245F8F);box.addView(count);Button plus=button("تسجيل تسبيحة");plus.setOnClickListener(v->{tasbihCount=(tasbihCount+1)%100;prefs.edit().putInt("tasbih_count",tasbihCount).apply();count.setText("عداد التسبيح: "+tasbihCount);});box.addView(plus);new AlertDialog.Builder(this).setTitle("تسبيح الزهراء عليها السلام").setMessage("الله أكبر 34 • الحمد لله 33 • سبحان الله 33").setView(box).setPositiveButton("إغلاق",null).setNeutralButton("تصفير",(d,w)->{tasbihCount=0;prefs.edit().putInt("tasbih_count",0).apply();}).show();}
    private void audioDialog(boolean adhan){Uri u=adhan?adhanUri:quranUri;String name=adhan?"الأذان":"القرآن";new AlertDialog.Builder(this).setTitle("صوت "+name).setMessage(u==null?"لم تختر ملفاً بعد":fileLabel(u,"ملف صوتي")).setPositiveButton("اختيار ملف",(d,w)->pickFile(adhan?PICK_ADHAN:PICK_QURAN)).setNeutralButton("تجربة",(d,w)->toggleAudio(u,name)).setNegativeButton("إغلاق",null).show();}
    private void reminderDialog(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);salawatInterval=new Spinner(this);String[] labels={"متوقف","كل دقيقة","كل 5 دقائق","كل 10 دقائق","كل 15 دقيقة","كل 30 دقيقة","كل 60 دقيقة"};ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);salawatInterval.setAdapter(a);int[] vals={0,1,5,10,15,30,60};int old=prefs.getInt("salawat_interval",0);for(int i=0;i<vals.length;i++)if(vals[i]==old)salawatInterval.setSelection(i);box.addView(salawatInterval);Button chooseVoice=button("اختيار ملف صوت تذكير الصلاة");chooseVoice.setOnClickListener(v->pickFile(PICK_SALAWAT));box.addView(chooseVoice);salawatName=text(salawatUri==null?"لم يتم اختيار تسجيل؛ سيُستخدم النطق العربي بالجهاز إن كان متاحاً":fileLabel(salawatUri,"ملف صوتي"),12,0xFF70879A);box.addView(salawatName);Button testVoice=button("تجربة صوت التذكير");testVoice.setOnClickListener(v->{Intent preview=new Intent(this,PrayerAudioService.class);if(salawatUri!=null)preview.putExtra("single_audio_uri",salawatUri.toString());else preview.putExtra("single_audio_text","هل صليت على محمد وآل محمد اليوم؟");if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(preview);else startService(preview);});box.addView(testVoice);quietHoursCheck=new CheckBox(this);quietHoursCheck.setText("ساعات هدوء 10 مساءً - 6 صباحاً");quietHoursCheck.setChecked(prefs.getBoolean("quiet_hours",false));box.addView(quietHoursCheck);new AlertDialog.Builder(this).setTitle("التذكير بالصلاة على محمد وآل محمد").setView(box).setPositiveButton("حفظ",(d,w)->{int[] v={0,1,5,10,15,30,60};int m=v[salawatInterval.getSelectedItemPosition()];prefs.edit().putInt("salawat_interval",m).putBoolean("quiet_hours",quietHoursCheck.isChecked()).apply();PrayerAlarmScheduler.scheduleSalawat(this,m);}).setNegativeButton("إلغاء",null).show();}
    private void refreshActiveSchedule(){
        Map<String,String> map=new HashMap<>();
        for(String key:new String[]{"fajr","dhuhr","asr","maghrib","isha"}) map.put(key,prefs.getString(key,""));
        PrayerAlarmScheduler.cancelAll(this);
        PrayerAlarmScheduler.scheduleAll(this,map);
        PrayerAlarmScheduler.scheduleSalawat(this,prefs.getInt("salawat_interval",0));
        if(prefs.getBoolean("show_prayer_notification",true))PrayerScheduleNotification.update(this,map);else PrayerScheduleNotification.cancel(this);
        PrayerTimesWidgetProvider.updateAll(this);
    }

    private void disableSchedule(){
        PrayerAlarmScheduler.cancelAll(this);
        prefs.edit().putBoolean("schedule_active",false).putBoolean("exact_alarm_setup_pending",false).apply();
        PrayerScheduleNotification.cancel(this);
        PrayerTimesWidgetProvider.updateAll(this);
        status.setText("تنبيهات الصلاة متوقفة.");
        Toast.makeText(this,"تم إيقاف تنبيهات الصلاة",Toast.LENGTH_SHORT).show();
    }

    private void activateSchedule(){
        Map<String,String> map=new HashMap<>();
        for(String k:new String[]{"fajr","dhuhr","asr","maghrib","isha"}) map.put(k,prefs.getString(k,""));
        if(map.values().stream().anyMatch(v->v==null||v.isEmpty())){
            Toast.makeText(this,"أدخل أوقات الصلوات أولاً",Toast.LENGTH_LONG).show(); return;
        }
        int before=10;
        try { before=Integer.parseInt(quranBeforeInput.getText().toString()); }
        catch(Exception e) { quranBeforeInput.setError("اكتب رقماً صحيحاً"); return; }
        if(before<1||before>180){quranBeforeInput.setError("من 1 إلى 180 دقيقة");return;}
        prefs.edit().putInt("quran_before_minutes",before).putBoolean("random_quran_track",randomQuranCheck!=null&&randomQuranCheck.isChecked()).putBoolean("show_prayer_notification",showPrayerNotificationCheck==null||showPrayerNotificationCheck.isChecked()).apply();
        if(android.os.Build.VERSION.SDK_INT>=31){
            AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
            if(!am.canScheduleExactAlarms()){
                prefs.edit().putBoolean("exact_alarm_setup_pending",true).apply();
                new AlertDialog.Builder(this)
                    .setMessage("حتى تعمل مواقيت الصلاة بدقة، اسمح للتطبيق بالتنبيهات الدقيقة من إعدادات الجهاز.")
                    .setPositiveButton("فتح الإعدادات",(d,w)->startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))))
                    .setNegativeButton("لاحقاً",null).show();
                status.setText("بانتظار إذن التنبيهات الدقيقة.");
                return;
            }
        }
        PrayerAlarmScheduler.cancelAll(this);
        PrayerAlarmScheduler.scheduleAll(this,map);
        PrayerAlarmScheduler.scheduleSalawat(this,prefs.getInt("salawat_interval",0));
        if(prefs.getBoolean("show_prayer_notification",true)) PrayerScheduleNotification.update(this,map); else PrayerScheduleNotification.cancel(this);
        prefs.edit().putBoolean("schedule_active",true).putBoolean("exact_alarm_setup_pending",false).apply();
        PrayerTimesWidgetProvider.updateAll(this);
        status.setText("تم تفعيل جدول الصلاة على هذا الجهاز.");
        Toast.makeText(this,"تم تفعيل تنبيهات الصلاة",Toast.LENGTH_LONG).show();
    }
    private void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 202);
        }
    }

    private void chooseCityDialog(){
        String[] names={"البصرة","بغداد","النجف الأشرف","كربلاء المقدسة","الكاظمية","الناصرية","العمارة","أربيل","الموصل"};
        double[][] coords={{30.5085,47.7804},{33.3152,44.3661},{32.0259,44.3358},{32.6160,44.0249},{33.3800,44.3400},{31.0570,46.2570},{31.8350,47.1440},{36.1900,44.0090},{36.3400,43.1300}};
        new AlertDialog.Builder(this).setTitle("اختر مدينتك").setItems(names,(d,which)->{
            double lat=coords[which][0],lon=coords[which][1];
            prefs.edit().putFloat("latitude",(float)lat).putFloat("longitude",(float)lon).putString("city_name",names[which]).putBoolean("use_location_calc",true).apply();
            Map<String,String> result=PrayerTimesCalculator.applyOffsets(
                    PrayerTimesCalculator.calculate(java.time.LocalDate.now(),lat,lon,18.0,4.0,14.0),prefs);
            SharedPreferences.Editor e=prefs.edit();for(String key:new String[]{"fajr","sunrise","dhuhr","asr","maghrib","isha"})e.putString(key,result.get(key));e.apply();
            PrayerTimesWidgetProvider.updateAll(this);
            if(prefs.getBoolean("schedule_active",false))refreshActiveSchedule();
            buildUi();
            Toast.makeText(this,"تم حساب أوقات تقريبية لمدينة "+names[which]+". راجع التقويم الرسمي لمكتب السيد السيستاني.",Toast.LENGTH_LONG).show();
        }).setNegativeButton("إلغاء",null).show();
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
            boolean precise=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
            for(String provider:lm.getProviders(true)) {
                if(!precise && LocationManager.GPS_PROVIDER.equals(provider))continue;
                try{
                    Location candidate=lm.getLastKnownLocation(provider);
                    if(candidate!=null) {
                        long age=System.currentTimeMillis()-candidate.getTime();
                        if(age>=0L && age<=6L*60L*60L*1000L && (best==null || candidate.getTime()>best.getTime())) best=candidate;
                    }
                }catch(SecurityException ignored){}
            }
            if(best==null) {
                Toast.makeText(this,"لم يصل موقع GPS بعد. فعّل الموقع وحاول مرة أخرى خارج المبنى.",Toast.LENGTH_LONG).show();
                return;
            }
            prefs.edit().putFloat("latitude",(float)best.getLatitude()).putFloat("longitude",(float)best.getLongitude()).putString("city_name","موقعي الحالي").putBoolean("use_location_calc",true).apply();
            Map<String,String> result=PrayerTimesCalculator.applyOffsets(
                    PrayerTimesCalculator.calculate(java.time.LocalDate.now(),
                        best.getLatitude(),best.getLongitude(),18.0,4.0,14.0),prefs);
            android.content.SharedPreferences.Editor saved=prefs.edit();
            for(int i=0;i<keys.length;i++) saved.putString(keys[i],result.get(keys[i]));
            saved.apply();
            PrayerTimesWidgetProvider.updateAll(this);
            if(prefs.getBoolean("schedule_active",false))refreshActiveSchedule();
            Toast.makeText(this,"حُسبت أوقات تقريبية. طابقها مع التقويم المحلي لمكتب السيد السيستاني.",Toast.LENGTH_LONG).show();
            buildUi();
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
        if(code==PICK_QURAN || code==PICK_ADHAN || code==PICK_SALAWAT) intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        startActivityForResult(intent, code);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if(requestCode==PICK_QURAN || requestCode==PICK_ADHAN || requestCode==PICK_SALAWAT) {
            String libraryKey=requestCode==PICK_QURAN?"quran_library":requestCode==PICK_ADHAN?"adhan_library":"salawat_library";
            java.util.LinkedHashSet<String> library=new java.util.LinkedHashSet<>(prefs.getStringSet(libraryKey,new java.util.LinkedHashSet<>()));
            if(data.getClipData()!=null) {
                for(int i=0;i<data.getClipData().getItemCount();i++) {
                    Uri item=data.getClipData().getItemAt(i).getUri();
                    if(item!=null) { keepUriPermission(item); library.add(item.toString()); }
                }
            } else if(data.getData()!=null) {
                Uri item=data.getData(); keepUriPermission(item); library.add(item.toString());
            }
            prefs.edit().putStringSet(libraryKey,library).apply();
            if(requestCode==PICK_SALAWAT) chooseSalawatFromLibrary(); else chooseAudioFromLibrary(requestCode);
            return;
        }
        if(data.getData()==null)return;
        Uri uri=data.getData(); keepUriPermission(uri);
        if(requestCode==PICK_SALAWAT) {
            salawatUri=uri; prefs.edit().putString("salawat_uri",uri.toString()).apply();
            Toast.makeText(this,"تم اختيار صوت التذكير",Toast.LENGTH_SHORT).show();
        } else if(requestCode==PICK_INTRO) {
            prefs.edit().putString("quran_intro_uri",uri.toString()).apply();
            Toast.makeText(this,"تم اختيار ملف الاستعاذة والبسملة",Toast.LENGTH_SHORT).show();
        } else if(requestCode==PICK_CLOSING) {
            prefs.edit().putString("quran_closing_uri",uri.toString()).apply();
            Toast.makeText(this,"تم اختيار ملف صدق الله العلي العظيم",Toast.LENGTH_SHORT).show();
        }
        refreshLabels();
    }

    private void keepUriPermission(Uri uri) {
        try { getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored) {}
    }

    private void chooseSalawatFromLibrary(){
        java.util.ArrayList<String> tracks=new java.util.ArrayList<>(prefs.getStringSet("salawat_library",new java.util.HashSet<>()));
        if(tracks.isEmpty()) { Toast.makeText(this,"لم تتم إضافة ملفات صوت للتذكير",Toast.LENGTH_SHORT).show(); return; }
        String[] labels=new String[tracks.size()];
        for(int i=0;i<tracks.size();i++) labels[i]=fileLabel(Uri.parse(tracks.get(i)),"صوت تذكير "+(i+1));
        int checked=Math.max(0,tracks.indexOf(prefs.getString("salawat_uri",null)));
        new AlertDialog.Builder(this).setTitle("اختر صوت الصلاة على محمد وآل محمد").setSingleChoiceItems(labels,checked,(dialog,which)->{
            salawatUri=Uri.parse(tracks.get(which));
            prefs.edit().putString("salawat_uri",salawatUri.toString()).apply();
            refreshLabels();
            dialog.dismiss();
            Toast.makeText(this,"تم اختيار صوت التذكير",Toast.LENGTH_SHORT).show();
        }).setNegativeButton("إغلاق",null).show();
    }

    private void chooseAudioFromLibrary(int requestCode) {
        boolean quran=requestCode==PICK_QURAN;
        java.util.Set<String> stored=prefs.getStringSet(quran?"quran_library":"adhan_library",new java.util.LinkedHashSet<>());
        java.util.ArrayList<String> values=new java.util.ArrayList<>(stored);
        if(values.isEmpty()) { Toast.makeText(this,"لم تتم إضافة ملفات صوتية",Toast.LENGTH_SHORT).show(); return; }
        String[] labels=new String[values.size()];
        for(int i=0;i<values.size();i++) labels[i]=fileLabel(Uri.parse(values.get(i)),"ملف صوتي "+(i+1));
        new AlertDialog.Builder(this).setTitle(quran?"اختر تلاوة القرآن":"اختر صوت الأذان")
            .setItems(labels,(d,which)->{
                Uri selected=Uri.parse(values.get(which));
                if(quran) { quranUri=selected; prefs.edit().putString("quran_uri",selected.toString()).apply(); }
                else { adhanUri=selected; prefs.edit().putString("adhan_uri",selected.toString()).apply(); }
                refreshLabels();
                Toast.makeText(this,"تم تحديد الصوت الافتراضي",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("إغلاق",null).show();
    }

    private void refreshLabels() {
        if (quranName != null) quranName.setText(fileLabel(quranUri, "لم يتم اختيار صوت القرآن"));
        if (adhanName != null) adhanName.setText(fileLabel(adhanUri, "لم يتم اختيار صوت الأذان"));
        if (salawatName != null) salawatName.setText(fileLabel(salawatUri, "لم يتم اختيار صوت التذكير"));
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
        if(before<1 || before>180) { quranBeforeInput.setError("اختر مدة من 1 إلى 180 دقيقة"); return false; }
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
        TextView t = text(s, 19, 0xFF245F8F); t.setTypeface(null, 1); root.addView(t);
    }
    private Button button(String s) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF347FB5));
        return b;
    }
    private void addSpace(LinearLayout l, int h) { View v = new View(this); l.addView(v, new LinearLayout.LayoutParams(1, dp(h))); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
