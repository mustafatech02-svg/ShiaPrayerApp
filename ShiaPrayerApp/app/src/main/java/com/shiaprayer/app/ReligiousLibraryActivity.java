package com.shiaprayer.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class ReligiousLibraryActivity extends Activity {
    private WebView reader;
    private TextView sourceNote;
    private static final String QURAN="https://quran.com";
    private static final String NAHJ="https://nahjulbalaghah.com/ar/";
    private static final String MAFATIH="https://lib.rafed.net/view.php?b_id=1731&type=c_fbook";
    private static final String SISTANI="https://www.sistani.org/arabic/book/17/971/";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xFFF1F7FC);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(14),dp(14),dp(20));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root);

        LinearLayout hero=card();
        hero.setBackground(gradient(0xFF164A78,0xFF347FB5));
        TextView title=label("المكتبة الدينية",25,0xFFFFFFFF,true);
        hero.addView(title);
        hero.addView(label("القرآن الكريم • الأدعية والزيارات • تراث أهل البيت",13,0xFFFFFFFF,false));
        root.addView(hero);
        gap(root,10);

        LinearLayout sources=card();
        sources.addView(label("اختر الكتاب أو المصدر",18,0xFF245F8F,true));
        addSourceButton(sources,"القرآن الكريم",QURAN,"النص والقراءة من Quran.com");
        addSourceButton(sources,"نهج البلاغة",NAHJ,"خطب ورسائل وحِكم منسوبة إلى أمير المؤمنين (ع).");
        addSourceButton(sources,"مفاتيح الجنان",MAFATIH,"كتاب الشيخ عباس القمي للأدعية والزيارات.");
        addSourceButton(sources,"المصادر والمراجع لدى مكتب السيد السيستاني",SISTANI,"مرجع ببليوغرافي يذكر طبعات ومراجع منها مفاتيح الجنان ونهج البلاغة.");
        addSourceButton(sources,"الأوقات الشرعية الرسمية – أرشيف مكتب السيد السيستاني","https://www.sistani.org/arabic/archive/26953/","إمساكيات رسمية موسمية حسب المدن؛ لا تمثل جدولاً يومياً دائماً لكل أيام السنة.");
        addSourceButton(sources,"إمساكية البصرة الرسمية – رمضان 1447هـ (2026م)","https://www.sistani.org/files-new/Imsakyat/1447h/Ims-Basrah-1447h.pdf","ملف PDF رسمي لمواقيت شهر رمضان في البصرة وضواحيها لعام 1447هـ فقط؛ ليس جدولاً سنوياً ولا مواقيت السنة الحالية. يذكر الملف أن وقت الفجر وفق رأي المشهور، وينقل احتياط التأخير 15 دقيقة لمن لم يطمئن بذلك.");
        addSourceButton(sources,"أحكام أوقات الفرائض اليومية – مكتب السيد السيستاني","https://www.sistani.org/arabic/qa/0268/","مرجع فقهي رسمي لحدود أوقات الصلاة وأحكامها، وليس جدول ساعات يومياً.");
        addSourceButton(sources,"جداول أسبوعية محسوبة على الجداول المنشورة – أورنا","https://orna.news/prayer-times","توقيتات محسوبة ومقارنة بجداول مكتب السيد السيستاني للمدن العراقية؛ ليست كلها جداول منشورة مباشرة من المكتب وقد تختلف دقائق.");
        addSourceButton(sources,"مكتبة الحديث والتحقيق والمصادر","https://hadith.maktaba-fiqhiya.com/","مكتبة بحثية تضم الكافي والكتب الأربعة ووسائل الشيعة وكامل الزيارات ومصادر الرجال؛ وجود الرواية لا يعني الحكم بصحتها تلقائياً.");
        addSourceButton(sources,"مكتبة الثقلين – الحديث والقرآن والأدعية","https://thaqalayn.com/ar","مكتبة شيعية للنصوص الحديثية والقرآن والأدعية مع إظهار مصادر الكتب.");
        addSourceButton(sources,"تلاوات القرآن الصوتية – ShiaSource","https://www.shiasource.com/audio/category/noble-quran/","فهرس تلاوات قرآنية للاستماع عبر الموقع؛ توفر التسجيلات وحقوقها تخضع للمصدر.");
        addSourceButton(sources,"مكتبة قرّاء وأذان شيعي – ShiaSource","https://www.shiasource.com/reciters/","فهرس خارجي لقراء يقدمون القرآن والأذان؛ الاستماع والتوافر يخضعان للموقع وحقوق أصحاب التسجيلات.");
        addSourceButton(sources,"أصوات الأذان الشيعي – PrayTimes","https://praytimes.org/docs/adhan","قائمة خارجية تضم تسجيلات أذان مصنفة ضمن القسم الشيعي؛ لا تُضمّن التسجيلات داخل التطبيق دون إذن.");
        addSourceButton(sources,"تسجيل أذان بصوت سعيد حاتم‌زاده ورمزيار – CC BY-SA 4.0","https://commons.wikimedia.org/wiki/File:AzaanMaahur.ogg","تسجيل أذان فارسي بمقام ماهور، مدته نحو 2:48. الترخيص يسمح بإعادة الاستخدام مع ذكر المؤلف ورابط CC BY-SA 4.0؛ إذا نُشر تعديل فيلزم ترخيص مشاركة مماثل. نزّل التسجيل من المصدر ثم استورده من إعدادات صوت الأذان.");
        addSourceButton(sources,"روضة – مكتبة صوتية شيعية","https://rawda.app/","مكتبة خارجية للقرآن والأدعية والزيارات والتسجيلات؛ تتوفر عبر موقعها وتطبيقها.");
        root.addView(sources);
        gap(root,10);

        LinearLayout note=card();
        note.addView(label("أمانة النقل والتوثيق",16,0xFF245F8F,true));
        note.addView(label("تُفتح النصوص والفهارس الصوتية من مصادرها المنشورة على الإنترنت؛ لذلك يلزم اتصال بالإنترنت. التسجيلات الخارجية لا تُضاف تلقائياً إلى مكتبة التطبيق؛ إذا أتاح المصدر تنزيلها، احفظ الملف على جهازك ثم استورده من إعدادات الصوت، مع مراعاة حقوق صاحب التسجيل. وجود الدعاء أو الحديث في كتاب لا يعني وحده ثبوت صحته سنداً. سنعرض اسم الكتاب والمصدر، ولا نضع حكماً بالصحة إلا بدليل مستقل.",13,0xFF5D6C62,false));
        root.addView(note);
        gap(root,10);

        sourceNote=label("اختر مصدراً لعرضه هنا.",12,0xFF7B887F,false);
        root.addView(sourceNote);
        reader=new WebView(this);
        reader.setWebViewClient(new WebViewClient());
        reader.getSettings().setJavaScriptEnabled(true);
        reader.getSettings().setDomStorageEnabled(true);
        reader.setBackgroundColor(0xFFFFFFFF);
        root.addView(reader,new LinearLayout.LayoutParams(-1,dp(560)));
        setContentView(scroll);
    }

    private void addSourceButton(LinearLayout parent,String title,String url,String desc) {
        Button b=new Button(this);
        b.setText(title+"  ↗");
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF347FB5));
        b.setOnClickListener(v->{sourceNote.setText(desc+"  •  المصدر: "+url);reader.loadUrl(url);});
        parent.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));
    }
    private LinearLayout card(){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15),dp(14),dp(15),dp(14));
        GradientDrawable g=new GradientDrawable();g.setColor(0xFFFFFFFF);g.setCornerRadius(dp(18));g.setStroke(dp(1),0xFFD8E8F4);
        c.setBackground(g);return c;
    }
    private GradientDrawable gradient(int a,int b){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(dp(20));return g;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.RIGHT);t.setPadding(0,dp(5),0,dp(5));if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private void gap(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onBackPressed(){
        if(reader!=null && reader.canGoBack()) reader.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy(){if(reader!=null)reader.destroy();super.onDestroy();}
}