package com.shiaprayer.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class NoorWisdomActivity extends Activity {
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFF1F7FC);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(18), dp(18), dp(18), dp(28));
        scroll.addView(root);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(22), dp(20), dp(22));
        GradientDrawable hb = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF164A78, 0xFF347FB5});
        hb.setCornerRadius(dp(24));
        hero.setBackground(hb);
        TextView eyebrow = label("مساحة للروح والعقل", 12, 0xFFEAF5FF);
        hero.addView(eyebrow);
        TextView title = label("من نور الحكمة", 27, 0xFFFFFFFF);
        title.setTypeface(null, Typeface.BOLD);
        hero.addView(title);
        hero.addView(label("كلمات نتأملها، وأدب نقرأه، ومعانٍ نعيشها", 13, 0xFFEAF5FF));
        root.addView(hero);

        gap(root, 16);
        section(root, "حِكم من نهج البلاغة", "نصوص منقولة كما وردت في نهج البلاغة، مع إبقاء التوثيق واضحاً وعدم وصفها بالصحيحة سنداً دون تحقيق رجالي مستقل.");
        wisdom(root, "قِيمَةُ كُلِّ امْرِئٍ مَا يُحْسِنُهُ", "نهج البلاغة، الحكمة 81 في ترقيم طبعة صبحي الصالح؛ وقد يختلف الرقم باختلاف الطبعات.");
        wisdom(root, "الحِكْمَةُ ضَالَّةُ المُؤْمِنِ، فَخُذِ الحِكْمَةَ وَلَوْ مِنْ أَهْلِ النِّفَاقِ.", "نهج البلاغة، الحكمة 80 في ترقيم طبعة صبحي الصالح؛ وقد يختلف الرقم باختلاف الطبعات.");
        wisdom(root, "لَا يَسْتَحِيَنَّ أَحَدٌ إِذَا سُئِلَ عَمَّا لَا يَعْلَمُ أَنْ يَقُولَ: لَا أَعْلَمُ.", "نهج البلاغة، الحكمة 82 في ترقيم طبعة صبحي الصالح؛ وهي ضمن وصية الخمس، وقد تختلف ألفاظ النسخ.");
        wisdom(root, "النَّاسُ أَعْدَاءُ مَا جَهِلُوا.", "نهج البلاغة، الحكمة 172 في ترقيم طبعة صبحي الصالح؛ وقد يختلف الرقم باختلاف الطبعات.");
        wisdom(root, "وَلَا تَكُنْ عَبْدَ غَيْرِكَ وَقَدْ جَعَلَكَ اللَّهُ حُرًّا.", "نهج البلاغة، الكتاب 31 إلى الإمام الحسن (عليه السلام).");

        gap(root, 10);
        section(root, "نفحات أدبية", "خواطر وأبيات أصلية للتأمل، وليست روايات ولا تُنسب إلى أهل البيت عليهم السلام.");
        LinearLayout poem = card();
        poem.addView(label("على درب النور", 18, 0xFF245F8F, true));
        poem.addView(label("إذا ضاقَ الطريقُ فكنْ رجاءً\nوإن طالَ المسيرُ فكنْ يقينَا\nوازرعْ في القلوبِ ضياءَ خيرٍ\nتجدْ أثرَ المحبّةِ ياسمينَا", 17, 0xFF39483F));
        poem.addView(label("نص أدبي أصلي أُعدّ لقسم طريق المؤمن.", 11, 0xFF8B958D));
        root.addView(poem);

        gap(root, 10);
        LinearLayout note = card();
        note.addView(label("منهج التوثيق", 16, 0xFF245F8F, true));
        note.addView(label("كل نص منقول سيُعرض مع اسم الكتاب والباب أو رقم الحكمة والطبعة متى توفرت. وكتاب نهج البلاغة مصدر أدبي وتراثي مهم، لكن ورود النص فيه وحده لا يعني أن كل نص فيه صحيح السند وفق اصطلاح علم الرجال. لن نضع وسم «صحيح» إلا بعد تحقق مستقل من السند والمصدر.", 13, 0xFF66736A));
        root.addView(note);

        TextView footer = label("طريق المؤمن • العلم أمانة", 12, 0xFF87948B);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(18), 0, 0);
        root.addView(footer);
        setContentView(scroll);
    }

    private void section(LinearLayout root, String title, String subtitle) {
        TextView t = label(title, 20, 0xFF245F8F, true);
        root.addView(t);
        TextView s = label(subtitle, 12, 0xFF7A877E);
        root.addView(s);
        gap(root, 8);
    }

    private void wisdom(LinearLayout root, String quote, String source) {
        LinearLayout c = card();
        c.addView(label("«" + quote + "»", 17, 0xFF397BAE, true));
        TextView src = label(source, 11, 0xFF7D8980);
        src.setPadding(0, dp(8), 0, 0);
        c.addView(src);
        root.addView(c);
        gap(root, 9);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(15), dp(16), dp(15));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(19));
        bg.setStroke(dp(1), 0xFFD8E8F4);
        c.setBackground(bg);
        c.setElevation(dp(1));
        return c;
    }

    private TextView label(String value, int size, int color) { return label(value, size, color, false); }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT);
        t.setLineSpacing(dp(4), 1f);
        t.setPadding(0, dp(3), 0, dp(3));
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private void gap(LinearLayout root, int h) {
        View v = new View(this);
        root.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }
}