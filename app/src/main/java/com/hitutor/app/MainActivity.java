package com.hitutor.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.ViewFlipper;

import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PURPLE = Color.rgb(91, 169, 88); // 草绿色主色
    private static final int INK = Color.rgb(42, 61, 45);
    private static final int MUTED = Color.rgb(105, 125, 108);
    private static final int BG = Color.rgb(244, 250, 241);
    private static final int SUNNY = Color.rgb(255, 204, 92);
    private static final int SKY = Color.rgb(111, 198, 229);
    private static final int CORAL = Color.rgb(255, 139, 112);
    private static final int MINT = Color.rgb(218, 244, 211);
    private FrameLayout root;
    private SharedPreferences prefs;
    private String lang = "zh";
    private int quizIndex = 0;
    private int quizScore = 0;

    private static class SubtitleCue {
        final long startMs;
        final long endMs;
        final String text;
        SubtitleCue(long startMs, long endMs, String text) {
            this.startMs = startMs;
            this.endMs = endMs;
            this.text = text;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("hitutor", MODE_PRIVATE);
        lang = prefs.getString("language", "zh");
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        showHome();
        if (!prefs.getBoolean("onboarding_done", false)) showOnboarding();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setLineSpacing(0, 1.15f); return view;
    }
    private void pad(View view, int x, int y) { view.setPadding(dp(x), dp(y), dp(x), dp(y)); }
    private LinearLayout column() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private LinearLayout row() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.HORIZONTAL); v.setGravity(Gravity.CENTER_VERTICAL); return v; }
    private Space space(int size) { Space s = new Space(this); s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(size))); return s; }
    private View divider() { View v = new View(this); v.setBackgroundColor(Color.rgb(232,234,242)); v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(1))); return v; }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this); b.setText(label); b.setTextSize(14); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackground(rounded(PURPLE, 14)); b.setOnClickListener(action); pad(b, 14, 6); return b;
    }

    private LinearLayout card() {
        LinearLayout c = column(); c.setBackground(rounded(Color.WHITE, 18)); pad(c, 18, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, dp(14)); c.setLayoutParams(lp); c.setElevation(dp(2));
        return c;
    }

    private LinearLayout page(String title, boolean back) {
        root.removeAllViews();
        LinearLayout shell = column(); shell.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        LinearLayout top = row(); top.setBackgroundColor(Color.rgb(248, 253, 245)); pad(top, 16, 9);
        if (back) { Button b = button("‹", v -> showHome()); b.setTextColor(PURPLE); b.setBackgroundColor(Color.TRANSPARENT); top.addView(b, new LinearLayout.LayoutParams(dp(48), dp(48))); }
        ImageView logo = new ImageView(this); logo.setImageResource(com.hitutor.app.R.drawable.hitutor_monkey); logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        top.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView brand = text(title, 20, INK, true); brand.setPadding(dp(10),0,0,0); top.addView(brand, new LinearLayout.LayoutParams(0,-2,1));
        shell.addView(top);
        ScrollView scroll = new ScrollView(this); LinearLayout content = column(); pad(content, 18, 20); scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1,0,1)); root.addView(shell);
        if (!back) shell.addView(bottomNav());
        return content;
    }

    private View bottomNav() {
        LinearLayout nav = row(); nav.setGravity(Gravity.CENTER); nav.setBackgroundColor(Color.rgb(248, 253, 245)); pad(nav, 8, 7);
        String[] names = {tr("首页","Home","Beranda"), tr("我的学习","Learning","Belajar"), tr("错题本","Mistakes","Soal Salah")};
        Runnable[] actions = {this::showHome, this::showLearning, this::showMistakes};
        for (int i=0;i<names.length;i++) { final int x=i; Button b=button(names[i],v->actions[x].run()); b.setTextColor(MUTED); b.setBackgroundColor(Color.TRANSPARENT); nav.addView(b,new LinearLayout.LayoutParams(0,dp(52),1)); }
        return nav;
    }

    private String tr(String zh, String en, String id) { return lang.equals("en") ? en : lang.equals("id") ? id : zh; }

    private LinearLayout onboardingPage() {
        LinearLayout page = column();
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        pad(page, 24, 18);
        page.setBackgroundColor(Color.rgb(253, 255, 251));
        return page;
    }

    private void showOnboarding() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(45, 52, 57, 82));
        FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(-1, -1);
        root.addView(overlay, overlayParams);

        LinearLayout dialog = column();
        dialog.setBackground(rounded(Color.WHITE, 26));
        dialog.setElevation(dp(12));
        FrameLayout.LayoutParams dialogParams = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        dialogParams.setMargins(dp(14), dp(18), dp(14), dp(18));
        overlay.addView(dialog, dialogParams);

        LinearLayout header = row();
        pad(header, 18, 10);
        ImageView miniMonkey = new ImageView(this);
        miniMonkey.setImageResource(R.drawable.hitutor_monkey);
        miniMonkey.setScaleType(ImageView.ScaleType.CENTER_CROP);
        header.addView(miniMonkey, new LinearLayout.LayoutParams(dp(38), dp(38)));
        TextView logoText = text("HiTutor", 18, INK, true);
        logoText.setPadding(dp(9), 0, 0, 0);
        header.addView(logoText, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner language = new Spinner(this);
        String[] languages = {"中文", "English", "Bahasa Indonesia"};
        language.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, languages));
        language.setSelection(lang.equals("en") ? 1 : lang.equals("id") ? 2 : 0, false);
        language.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String next = position == 1 ? "en" : position == 2 ? "id" : "zh";
                if (!next.equals(lang)) {
                    lang = next;
                    prefs.edit().putString("language", lang).apply();
                    root.removeView(overlay);
                    showOnboarding();
                }
            }
        });
        header.addView(language, new LinearLayout.LayoutParams(dp(158), dp(48)));
        dialog.addView(header);
        dialog.addView(divider());

        ViewFlipper flipper = new ViewFlipper(this);
        dialog.addView(flipper, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout first = onboardingPage();
        first.addView(space(22));
        ImageView heroMonkey = new ImageView(this);
        heroMonkey.setImageResource(R.drawable.hitutor_monkey);
        heroMonkey.setScaleType(ImageView.ScaleType.CENTER_CROP);
        first.addView(heroMonkey, new LinearLayout.LayoutParams(dp(205), dp(205)));
        first.addView(space(22));
        TextView welcome = text(tr("认识你的 AI 学习伙伴", "Meet your AI learning companion", "Kenali teman belajar AI-mu"), 14, PURPLE, true);
        welcome.setGravity(Gravity.CENTER); first.addView(welcome);
        first.addView(space(10));
        TextView slogan = text(tr(
            "孩子的第一位 AI 老师，价格还不到一杯咖啡。",
            "Your child's first AI teacher costs less than a cup of coffee.",
            "Guru AI pertama anak Anda, harganya lebih murah dari secangkir kopi."
        ), 24, INK, true);
        slogan.setGravity(Gravity.CENTER); first.addView(slogan);
        first.addView(space(12));
        TextView firstHint = text(tr("每天陪伴，因材施教。", "Personalized learning, every day.", "Belajar sesuai kebutuhan, setiap hari."), 14, MUTED, false);
        firstHint.setGravity(Gravity.CENTER); first.addView(firstHint);
        flipper.addView(first);

        LinearLayout second = onboardingPage();
        second.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        second.addView(space(14));
        TextView profileTitle = text(tr("为孩子定制学习内容", "Personalize the learning journey", "Sesuaikan perjalanan belajar"), 23, INK, true);
        profileTitle.setGravity(Gravity.CENTER); second.addView(profileTitle);
        TextView profileHint = text(tr("选择学段、年级与学科", "Choose level, grade, and subject", "Pilih jenjang, kelas, dan mata pelajaran"), 14, MUTED, false);
        profileHint.setGravity(Gravity.CENTER); second.addView(profileHint);
        second.addView(space(22));
        LinearLayout selectorCard = card();
        selectorCard.setElevation(0);
        selectorCard.setBackground(rounded(Color.rgb(247, 248, 253), 18));
        selectorCard.addView(text(tr("学段", "School level", "Jenjang sekolah"), 13, MUTED, true));
        Spinner levelSpinner = new Spinner(this);
        String[] levels = {tr("小学", "Primary school", "Sekolah Dasar"), tr("初中", "Junior high", "Sekolah Menengah Pertama")};
        levelSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, levels));
        selectorCard.addView(levelSpinner, new LinearLayout.LayoutParams(-1, dp(52)));
        selectorCard.addView(text(tr("年级", "Grade", "Kelas"), 13, MUTED, true));
        Spinner gradeSpinner = new Spinner(this); selectorCard.addView(gradeSpinner, new LinearLayout.LayoutParams(-1, dp(52)));
        selectorCard.addView(text(tr("学科", "Subject", "Mata pelajaran"), 13, MUTED, true));
        Spinner subjectSpinner = new Spinner(this); selectorCard.addView(subjectSpinner, new LinearLayout.LayoutParams(-1, dp(52)));
        second.addView(selectorCard, new LinearLayout.LayoutParams(-1, -2));
        levelSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                boolean primary = position == 0;
                String[] grades = primary
                    ? new String[]{tr("小学一年级", "Grade 1", "Kelas 1 SD"), tr("小学二年级", "Grade 2", "Kelas 2 SD"), tr("小学三年级", "Grade 3", "Kelas 3 SD"), tr("小学四年级", "Grade 4", "Kelas 4 SD"), tr("小学五年级", "Grade 5", "Kelas 5 SD"), tr("小学六年级", "Grade 6", "Kelas 6 SD")}
                    : new String[]{tr("初中一年级", "Grade 7", "Kelas 7 SMP"), tr("初中二年级", "Grade 8", "Kelas 8 SMP"), tr("初中三年级", "Grade 9", "Kelas 9 SMP")};
                String[] subjects = primary
                    ? new String[]{tr("数学", "Mathematics", "Matematika"), tr("印尼语", "Indonesian", "Bahasa Indonesia"), tr("英语", "English", "Bahasa Inggris"), tr("科学", "Science", "IPAS"), tr("公民教育", "Civics", "Pendidikan Pancasila"), tr("宗教教育", "Religious Studies", "Pendidikan Agama"), tr("艺术与文化", "Arts and Culture", "Seni Budaya"), tr("体育", "Physical Education", "PJOK")}
                    : new String[]{tr("数学", "Mathematics", "Matematika"), tr("印尼语", "Indonesian", "Bahasa Indonesia"), tr("英语", "English", "Bahasa Inggris"), tr("自然科学", "Natural Science", "IPA"), tr("社会科学", "Social Science", "IPS"), tr("公民教育", "Civics", "Pendidikan Pancasila"), tr("宗教教育", "Religious Studies", "Pendidikan Agama"), tr("信息技术", "Informatics", "Informatika")};
                gradeSpinner.setAdapter(new ArrayAdapter<>(MainActivity.this, android.R.layout.simple_spinner_dropdown_item, grades));
                subjectSpinner.setAdapter(new ArrayAdapter<>(MainActivity.this, android.R.layout.simple_spinner_dropdown_item, subjects));
                prefs.edit().putString("school_level", primary ? "primary" : "junior").apply();
            }
        });
        gradeSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> prefs.edit().putInt("grade_index", position).apply()));
        subjectSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> prefs.edit().putInt("subject_index", position).apply()));
        flipper.addView(second);

        LinearLayout third = onboardingPage();
        third.addView(space(12));
        TextView exploreTitle = text(tr("一个世界，无限探索", "One world, endless discovery", "Satu dunia, eksplorasi tanpa batas"), 24, INK, true);
        exploreTitle.setGravity(Gravity.CENTER); third.addView(exploreTitle);
        third.addView(new ConceptMapView(), new LinearLayout.LayoutParams(-1, 0, 1));
        TextView exploreCopy = text(tr(
            "海量教材、教学视频、教育类游戏，等你探索。",
            "A world of textbooks, learning videos, and educational games is waiting for you.",
            "Beragam buku pelajaran, video pembelajaran, dan gim edukasi menantimu."
        ), 17, MUTED, false);
        exploreCopy.setGravity(Gravity.CENTER); third.addView(exploreCopy);
        third.addView(space(12));
        flipper.addView(third);

        LinearLayout footer = row();
        pad(footer, 16, 10);
        Button previous = button("‹", view -> {});
        previous.setTextColor(PURPLE); previous.setBackgroundColor(Color.TRANSPARENT);
        TextView dots = text("●  ○  ○", 16, PURPLE, true); dots.setGravity(Gravity.CENTER);
        Button next = button(tr("下一页 →", "Next →", "Berikutnya →"), view -> {});
        footer.addView(previous, new LinearLayout.LayoutParams(dp(64), dp(50)));
        footer.addView(dots, new LinearLayout.LayoutParams(0, dp(50), 1));
        footer.addView(next, new LinearLayout.LayoutParams(dp(128), dp(50)));
        dialog.addView(footer);

        final int[] currentPage = {0};
        Runnable renderControls = () -> {
            int page = currentPage[0];
            flipper.setDisplayedChild(page);
            dots.setText(page == 0 ? "●  ○  ○" : page == 1 ? "○  ●  ○" : "○  ○  ●");
            previous.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
            next.setText(page == 2 ? "Let's go →" : tr("下一页 →", "Next →", "Berikutnya →"));
        };
        previous.setOnClickListener(view -> { if (currentPage[0] > 0) { currentPage[0]--; renderControls.run(); } });
        next.setOnClickListener(view -> {
            if (currentPage[0] < 2) { currentPage[0]++; renderControls.run(); }
            else { prefs.edit().putBoolean("onboarding_done", true).apply(); root.removeView(overlay); showHome(); }
        });
        View.OnTouchListener swipeListener = new View.OnTouchListener() {
            float downX;
            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) { downX = event.getX(); return true; }
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    float delta = event.getX() - downX;
                    if (Math.abs(delta) > dp(70)) {
                        if (delta < 0 && currentPage[0] < 2) currentPage[0]++;
                        else if (delta > 0 && currentPage[0] > 0) currentPage[0]--;
                        renderControls.run();
                    }
                    return true;
                }
                return true;
            }
        };
        first.setOnTouchListener(swipeListener);
        second.setOnTouchListener(swipeListener);
        third.setOnTouchListener(swipeListener);
        renderControls.run();
    }

    private interface SelectionCallback { void selected(int position); }
    private static class SimpleSelectionListener implements android.widget.AdapterView.OnItemSelectedListener {
        private final SelectionCallback callback;
        SimpleSelectionListener(SelectionCallback callback) { this.callback = callback; }
        @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) { callback.selected(position); }
    }

    private class ConceptMapView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ConceptMapView() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float[][] nodes = {{w * .23f, h * .25f}, {w * .77f, h * .25f}, {cx, h * .78f}};
            paint.setStrokeWidth(dp(3)); paint.setColor(Color.rgb(220, 220, 249));
            for (float[] node : nodes) canvas.drawLine(cx, cy, node[0], node[1], paint);
            drawConceptNode(canvas, cx, cy, dp(64), PURPLE, "Tutor AI", Color.WHITE);
            drawConceptNode(canvas, nodes[0][0], nodes[0][1], dp(48), Color.rgb(255, 238, 187), tr("教材", "Books", "Buku"), INK);
            drawConceptNode(canvas, nodes[1][0], nodes[1][1], dp(48), Color.rgb(213, 242, 252), tr("视频", "Videos", "Video"), INK);
            drawConceptNode(canvas, nodes[2][0], nodes[2][1], dp(48), Color.rgb(255, 222, 213), tr("游戏", "Games", "Gim"), INK);
        }
        private void drawConceptNode(Canvas canvas, float x, float y, float radius, int color, String label, int textColor) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(color); canvas.drawCircle(x, y, radius, paint);
            paint.setColor(textColor); paint.setTextSize(dp(14)); paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics metrics = paint.getFontMetrics();
            canvas.drawText(label, x, y - (metrics.ascent + metrics.descent) / 2, paint);
        }
    }

    private String[] question(int index) {
        if (index == 0) return new String[]{
            tr("在直角三角形中，两条直角边分别为 3 和 4，斜边长是多少？", "A right triangle has legs of 3 and 4. What is its hypotenuse?", "Segitiga siku-siku memiliki sisi 3 dan 4. Berapa sisi miringnya?"),
            "4", "5", "6", "7", "2"
        };
        if (index == 1) return new String[]{
            tr("斜边长为 13，一条直角边长为 5，另一条直角边是多少？", "The hypotenuse is 13 and one leg is 5. How long is the other leg?", "Sisi miringnya 13 dan satu sisi 5. Berapa panjang sisi lainnya?"),
            "8", "10", "12", "14", "3"
        };
        return new String[]{
            tr("哪组数可以作为直角三角形的三边长？", "Which set can form the sides of a right triangle?", "Kelompok angka mana yang dapat membentuk segitiga siku-siku?"),
            "2、3、4", "5、6、7", "6、8、10", "7、8、9", "3"
        };
    }

    private List<SubtitleCue> loadSubtitles(int resourceId) {
        List<SubtitleCue> cues = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getResources().openRawResource(resourceId)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.contains("-->")) continue;
                String[] times = line.split("-->");
                long start = parseVttTime(times[0].trim());
                long end = parseVttTime(times[1].trim().split("\\s+")[0]);
                StringBuilder caption = new StringBuilder();
                while ((line = reader.readLine()) != null && !line.trim().isEmpty()) {
                    if (caption.length() > 0) caption.append('\n');
                    caption.append(line.trim().replaceAll("<[^>]+>", ""));
                }
                if (caption.length() > 0) cues.add(new SubtitleCue(start, end, caption.toString()));
            }
        } catch (Exception ignored) {
            toast(tr("字幕加载失败", "Unable to load subtitles", "Subtitle gagal dimuat"));
        }
        return cues;
    }

    private long parseVttTime(String value) {
        String normalized = value.replace(',', '.');
        String[] parts = normalized.split(":");
        double seconds = Double.parseDouble(parts[parts.length - 1]);
        long minutes = Long.parseLong(parts[parts.length - 2]);
        long hours = parts.length == 3 ? Long.parseLong(parts[0]) : 0;
        return (long) ((hours * 3600 + minutes * 60 + seconds) * 1000);
    }

    private void showHome() {
        LinearLayout content = page("HiTutor", false);
        LinearLayout languageRow = row(); languageRow.addView(text(tr("语言","Language","Bahasa"),13,MUTED,true),new LinearLayout.LayoutParams(0,-2,1));
        Spinner spinner = new Spinner(this); String[] options={"中文","English","Bahasa Indonesia"};
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options));
        spinner.setSelection(lang.equals("en")?1:lang.equals("id")?2:0, false);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){} public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String next=pos==1?"en":pos==2?"id":"zh";if(!next.equals(lang)){lang=next;prefs.edit().putString("language",lang).apply();showHome();}}});
        languageRow.addView(spinner,new LinearLayout.LayoutParams(dp(180),dp(48))); content.addView(languageRow);

        LinearLayout hello = row(); hello.setPadding(0,dp(16),0,dp(20));
        ImageView monkey = new ImageView(this); monkey.setImageResource(R.drawable.hitutor_monkey); monkey.setScaleType(ImageView.ScaleType.CENTER_CROP); hello.addView(monkey,new LinearLayout.LayoutParams(dp(58),dp(58)));
        LinearLayout greeting=column(); greeting.setPadding(dp(12),0,0,0); greeting.addView(text(tr("你好，小知同学 👋","Hello, Xiaozhi 👋","Halo, Xiaozhi 👋"),24,INK,true)); greeting.addView(text(tr("今天也要保持好奇","Stay curious today","Tetap ingin tahu hari ini"),13,MUTED,false)); hello.addView(greeting); content.addView(hello);

        LinearLayout streak=card(); streak.setBackground(rounded(Color.rgb(255, 247, 216), 18)); streak.addView(text(tr("连续学习 7 天 🔥","7-day learning streak 🔥","Belajar 7 hari berturut-turut 🔥"),16,INK,true)); streak.addView(text(tr("本周完成 4 个知识点，继续保持！","4 topics completed this week—keep going!","4 topik selesai minggu ini—lanjutkan!"),12,MUTED,false)); content.addView(streak);
        content.addView(text(tr("学习工具","Learning tools","Fitur belajar"),19,INK,true)); content.addView(space(10));
        LinearLayout tools=row(); String[] toolNames={tr("拍照答题","Snap & Solve","Foto & Jawab"),tr("学习笔记","Notes","Catatan"),tr("练习题","Practice","Latihan")};
        int[] toolColors={Color.rgb(225,246,218),Color.rgb(216,242,252),Color.rgb(255,232,217)};
        for(int i=0;i<toolNames.length;i++){Button b=button(toolNames[i],v->toast(tr("功能开发中","Coming soon","Segera hadir"))); b.setTextColor(INK); b.setBackground(rounded(toolColors[i],16)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(68),1);lp.setMargins(dp(3),0,dp(3),0);tools.addView(b,lp);} content.addView(tools); content.addView(space(24));
        content.addView(text(tr("推荐课程","Recommended course","Kursus rekomendasi"),20,INK,true)); content.addView(space(10));
        LinearLayout course=card(); course.setBackground(rounded(Color.rgb(235, 249, 229), 20)); course.addView(text(tr("数学 · 一年级","Math · Grade 1","Matematika · Kelas 1"),12,PURPLE,true)); course.addView(text(tr("勾股定理：从概念到应用","Pythagorean Theorem: Basics to Practice","Teorema Pythagoras: Dasar hingga Praktik"),18,INK,true)); course.addView(text(tr("王老师 · 12 分钟 · 中文字幕","Ms. Wang · 12 min · English subtitles","Bu Wang · 12 menit · Subtitle Indonesia"),12,MUTED,false)); course.addView(space(12)); course.addView(button(tr("开始学习 →","Start lesson →","Mulai belajar →"),v->showLesson())); content.addView(course);
    }

    private void showLesson() {
        LinearLayout content=page(tr("视频学习","Video Lesson","Pelajaran Video"),true);
        TextView title=text(tr("勾股定理","Pythagorean Theorem","Teorema Pythagoras"),24,INK,true); content.addView(title); content.addView(space(8));
        VideoView video=new VideoView(this); video.setVideoURI(Uri.parse("android.resource://"+getPackageName()+"/"+R.raw.pythagorean_theorem));
        int subtitleRes = lang.equals("en") ? R.raw.pythagorean_theorem_en : lang.equals("id") ? R.raw.pythagorean_theorem_id : R.raw.pythagorean_theorem_zh;
        List<SubtitleCue> cues = loadSubtitles(subtitleRes);
        FrameLayout videoFrame = new FrameLayout(this);
        videoFrame.setBackgroundColor(Color.BLACK);
        videoFrame.addView(video, new FrameLayout.LayoutParams(-1, -1));
        TextView subtitle = text("", 16, Color.WHITE, true);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setBackgroundColor(Color.argb(178, 0, 0, 0));
        subtitle.setShadowLayer(3, 1, 1, Color.BLACK);
        subtitle.setVisibility(View.INVISIBLE);
        pad(subtitle, 10, 6);
        FrameLayout.LayoutParams subtitleParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        subtitleParams.setMargins(dp(16), 0, dp(16), dp(38));
        videoFrame.addView(subtitle, subtitleParams);
        Handler subtitleHandler = new Handler(Looper.getMainLooper());
        Runnable subtitleUpdater = new Runnable() {
            @Override public void run() {
                if (!video.isAttachedToWindow()) return;
                long position = video.getCurrentPosition();
                String current = "";
                for (SubtitleCue cue : cues) {
                    if (position >= cue.startMs && position <= cue.endMs) { current = cue.text; break; }
                }
                subtitle.setText(current);
                subtitle.setVisibility(current.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                subtitleHandler.postDelayed(this, 150);
            }
        };
        video.setOnPreparedListener(mp -> subtitleHandler.post(subtitleUpdater));
        video.setMediaController(new android.widget.MediaController(this));
        video.setOnCompletionListener(mp -> toast(tr("课程完成，可以开始测试了","Lesson complete—ready for the quiz","Pelajaran selesai—siap untuk kuis")));
        content.addView(videoFrame,new LinearLayout.LayoutParams(-1,dp(230))); content.addView(space(14));
        LinearLayout tutor=card(); tutor.addView(text("Tutor AI",18,PURPLE,true)); tutor.addView(text(tr("可以边看视频边提问。当前为本地演示回答。","Ask while watching. Answers are simulated locally.","Tanyakan sambil menonton. Jawaban disimulasikan secara lokal."),13,MUTED,false));
        EditText input=new EditText(this); input.setHint(tr("输入你的问题…","Type your question…","Ketik pertanyaan…")); tutor.addView(input); tutor.addView(button(tr("询问 Tutor","Ask Tutor","Tanya Tutor"),v->{if(input.getText().length()>0)toast(tr("记住：勾股定理只适用于直角三角形。","Remember: the theorem applies to right triangles.","Ingat: teorema ini berlaku pada segitiga siku-siku."));})); content.addView(tutor);
        content.addView(button(tr("开始课后测验","Start quiz","Mulai kuis"),v->startQuiz()));
    }

    private void startQuiz(){quizIndex=0;quizScore=0;showQuestion();}
    private void showQuestion(){
        LinearLayout content=page(tr("课后测验","Lesson Quiz","Kuis Pelajaran"),true); String[] q=question(quizIndex);
        content.addView(text(tr("第 ","Question ","Soal ")+(quizIndex+1)+" / 3",14,PURPLE,true)); content.addView(space(10)); content.addView(text(q[0],20,INK,true)); content.addView(space(16));
        for(int i=1;i<=4;i++){final int answer=i;Button option=button((char)('A'+i-1)+"  "+q[i],v->answer(answer,Integer.parseInt(q[5]),q[0]));option.setTextColor(INK);option.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(58));lp.setMargins(0,0,0,dp(9));content.addView(option,lp);}
    }
    private void answer(int selected,int correct,String question){if(selected==correct)quizScore++;else{String old=prefs.getString("mistakes","");if(!old.contains(question))prefs.edit().putString("mistakes",old+question+"\n").apply();}quizIndex++;if(quizIndex<3)showQuestion();else showResult();}
    private void showResult(){LinearLayout content=page(tr("测试结果","Quiz Result","Hasil Kuis"),true);content.setGravity(Gravity.CENTER_HORIZONTAL);content.addView(space(40));content.addView(text(quizScore+" / 3",42,PURPLE,true));content.addView(text(tr("完成！错题已自动加入错题本。","Complete! Mistakes were saved.","Selesai! Jawaban salah telah disimpan."),15,MUTED,false));content.addView(space(24));content.addView(button(tr("查看错题本","View mistakes","Lihat soal salah"),v->showMistakes()));}

    private void showLearning(){LinearLayout content=page(tr("我的学习","My Learning","Belajar Saya"),false);LinearLayout grade=card();grade.addView(text("A+",42,PURPLE,true));grade.addView(text(tr("综合得分 92 · 表现优秀","Score 92 · Excellent","Skor 92 · Sangat baik"),16,INK,true));content.addView(grade);String[] subjects={tr("数学 · 已掌握 3 个知识点","Math · 3 topics mastered","Matematika · 3 topik dikuasai"),tr("语文 · 尚未学习","Chinese · Not started","Bahasa Mandarin · Belum dimulai"),tr("英语 · 尚未学习","English · Not started","Bahasa Inggris · Belum dimulai"),tr("物理 · 尚未学习","Physics · Not started","Fisika · Belum dimulai")};for(String subject:subjects){LinearLayout c=card();c.addView(text(subject,16,INK,true));content.addView(c);}}
    private void showMistakes(){LinearLayout content=page(tr("错题本","Mistakes","Soal Salah"),false);String saved=prefs.getString("mistakes","");if(saved.isEmpty()){content.addView(space(60));content.addView(text(tr("还没有错题 🎉","No mistakes yet 🎉","Belum ada soal salah 🎉"),22,INK,true));content.addView(text(tr("完成测验后，答错的题会自动收录在这里。","Wrong quiz answers will appear here.","Jawaban kuis yang salah akan muncul di sini."),14,MUTED,false));}else{for(String question:saved.split("\n")){if(question.isEmpty())continue;LinearLayout c=card();c.addView(text(question,16,INK,true));c.addView(text(tr("勾股定理 · 待复习","Pythagorean theorem · Review needed","Teorema Pythagoras · Perlu ditinjau"),12,Color.rgb(230,112,80),true));content.addView(c);}content.addView(button(tr("清空错题","Clear mistakes","Hapus semua"),v->{prefs.edit().remove("mistakes").apply();showMistakes();}));}}
    private void toast(String message){android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();}
}
