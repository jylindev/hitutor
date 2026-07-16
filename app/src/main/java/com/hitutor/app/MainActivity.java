package com.hitutor.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.RectF;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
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
import java.util.Calendar;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Locale;
import java.text.SimpleDateFormat;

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
    private Bitmap colorHouseSprite;
    private Bitmap grayHouseSprite;
    private Bitmap levelStarSprite;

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
        return page(title, back, 0);
    }

    private LinearLayout page(String title, boolean back, int activeNav) {
        root.removeAllViews();
        LinearLayout shell = column(); shell.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        LinearLayout top = row(); top.setBackgroundColor(Color.rgb(248, 253, 245)); pad(top, 16, 9);
        if (back) { Button b = button("‹", v -> showHome()); b.setTextColor(PURPLE); b.setBackgroundColor(Color.TRANSPARENT); top.addView(b, new LinearLayout.LayoutParams(dp(48), dp(48))); }
        ImageView logo = new ImageView(this); loadAnimatedMonkey(logo);
        top.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView brand = text(title, 20, INK, true); brand.setPadding(dp(10),0,0,0); top.addView(brand, new LinearLayout.LayoutParams(0,-2,1));
        shell.addView(top);
        ScrollView scroll = new ScrollView(this); LinearLayout content = column(); pad(content, 18, 20); scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1,0,1)); root.addView(shell);
        if (!back) shell.addView(bottomNav(activeNav));
        return content;
    }

    private View bottomNav(int activeNav) {
        LinearLayout nav = row(); nav.setGravity(Gravity.CENTER); nav.setBackgroundColor(Color.rgb(248, 253, 245)); pad(nav, 5, 5);
        nav.addView(navItem(R.drawable.ic_home, tr("学习", "Learn", "Belajar"), activeNav == 0, this::showHome), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(navItem(R.drawable.ic_calendar, tr("计划", "Plan", "Rencana"), activeNav == 1, this::showPlan), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(navItem(R.drawable.ic_community, tr("社区", "Community", "Komunitas"), activeNav == 2, this::showCommunity), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(navItem(R.drawable.ic_person, tr("我的", "Me", "Saya"), activeNav == 3, this::showLearning), new LinearLayout.LayoutParams(0, dp(62), 1));
        return nav;
    }

    private View navItem(int iconRes, String label, boolean active, Runnable action) {
        LinearLayout item = column(); item.setGravity(Gravity.CENTER); item.setOnClickListener(view -> action.run());
        ImageView icon = new ImageView(this); icon.setImageResource(iconRes); icon.setColorFilter(active ? PURPLE : MUTED);
        item.addView(icon, new LinearLayout.LayoutParams(dp(25), dp(25)));
        TextView name = text(label, 11, active ? PURPLE : MUTED, active); name.setGravity(Gravity.CENTER); name.setPadding(0, dp(3), 0, 0); item.addView(name);
        return item;
    }

    private void loadAnimatedMonkey(ImageView target) {
        target.setScaleType(ImageView.ScaleType.FIT_CENTER);
        target.setBackgroundColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                Drawable drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(getResources(), R.drawable.hitutor_monkey_animated));
                target.setImageDrawable(drawable);
                if (drawable instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) drawable).start();
                return;
            } catch (Exception ignored) {}
        }
        target.setImageResource(R.drawable.hitutor_monkey_animated);
    }

    private String tr(String zh, String en, String id) { return lang.equals("en") ? en : lang.equals("id") ? id : zh; }

    private boolean level13MissionDone(int mission) {
        if (mission == 0) return prefs.getBoolean("level_1_3_video", false);
        if (mission == 1) return prefs.getBoolean("level_1_3_ai", false);
        return prefs.getBoolean("level_1_3_practice", false);
    }

    private int level13Stars() {
        int stars = 0;
        for (int mission = 0; mission < 3; mission++) if (level13MissionDone(mission)) stars++;
        return stars;
    }

    private int totalAdventureStars() { return 5 + level13Stars(); }

    private Bitmap houseSprite(boolean completed) {
        if (completed && colorHouseSprite == null) colorHouseSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_house_color));
        if (!completed && grayHouseSprite == null) grayHouseSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_house_gray));
        return completed ? colorHouseSprite : grayHouseSprite;
    }

    private Bitmap levelStarSprite() {
        if (levelStarSprite == null) levelStarSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_star));
        return levelStarSprite;
    }

    private Bitmap removeExteriorWhite(Bitmap source) {
        int width = source.getWidth(), height = source.getHeight(), count = width * height;
        int[] pixels = new int[count]; source.getPixels(pixels, 0, width, 0, 0, width, height);
        boolean[] exterior = new boolean[count]; int[] queue = new int[count]; int tail = 0;
        for (int x = 0; x < width; x++) {
            int top = x, bottom = (height - 1) * width + x;
            if (isExteriorWhite(pixels[top])) { exterior[top] = true; queue[tail++] = top; }
            if (!exterior[bottom] && isExteriorWhite(pixels[bottom])) { exterior[bottom] = true; queue[tail++] = bottom; }
        }
        for (int y = 1; y < height - 1; y++) {
            int left = y * width, right = left + width - 1;
            if (isExteriorWhite(pixels[left])) { exterior[left] = true; queue[tail++] = left; }
            if (!exterior[right] && isExteriorWhite(pixels[right])) { exterior[right] = true; queue[tail++] = right; }
        }
        for (int head = 0; head < tail; head++) {
            int index = queue[head], x = index % width;
            int neighbour = index - width;
            if (neighbour >= 0 && !exterior[neighbour] && isExteriorWhite(pixels[neighbour])) { exterior[neighbour] = true; queue[tail++] = neighbour; }
            neighbour = index + width;
            if (neighbour < count && !exterior[neighbour] && isExteriorWhite(pixels[neighbour])) { exterior[neighbour] = true; queue[tail++] = neighbour; }
            neighbour = index - 1;
            if (x > 0 && !exterior[neighbour] && isExteriorWhite(pixels[neighbour])) { exterior[neighbour] = true; queue[tail++] = neighbour; }
            neighbour = index + 1;
            if (x < width - 1 && !exterior[neighbour] && isExteriorWhite(pixels[neighbour])) { exterior[neighbour] = true; queue[tail++] = neighbour; }
        }
        for (int index = 0; index < count; index++) {
            if (!exterior[index]) continue;
            int color = pixels[index]; int red = Color.red(color), green = Color.green(color), blue = Color.blue(color);
            int minimum = Math.min(red, Math.min(green, blue));
            int alpha = Math.min(Color.alpha(color), Math.max(0, (255 - minimum) * 7));
            pixels[index] = Color.argb(alpha, red, green, blue);
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
    }

    private boolean isExteriorWhite(int color) {
        int red = Color.red(color), green = Color.green(color), blue = Color.blue(color);
        int minimum = Math.min(red, Math.min(green, blue)), maximum = Math.max(red, Math.max(green, blue));
        return minimum > 210 && maximum - minimum < 28;
    }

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
        loadAnimatedMonkey(miniMonkey);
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
        loadAnimatedMonkey(heroMonkey);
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

    private class InteractiveGameMap extends ViewGroup {
        private final Bitmap mapBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.game_map_full);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Each coordinate is the point where the house meets the road, ordered from left to upper-right.
        private final float[][] houses = {{205, 435}, {440, 430}, {585, 620}, {825, 675}, {1035, 590}, {1210, 440}, {1390, 315}};
        private static final int LEVEL_VIEW_WIDTH = 280;
        private static final int LEVEL_VIEW_HEIGHT = 280;
        private float mapScale;
        private float offsetX;
        private float offsetY;
        private float lastX;
        private float lastY;
        private float downX;
        private float downY;
        private boolean moved;

        InteractiveGameMap() {
            super(MainActivity.this);
            setWillNotDraw(false);
            setClipChildren(false);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            for (int level = 1; level <= houses.length; level++) {
                LevelHouseView house = new LevelHouseView(level);
                house.setOnClickListener(view -> {
                    int selectedLevel = ((LevelHouseView) view).level;
                    if (selectedLevel <= 3) showLevelMission(selectedLevel);
                });
                addView(house);
            }
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            setMeasuredDimension(width, height);
            if (mapScale <= 0 && width > 0 && height > 0) {
                mapScale = Math.max(width / (float) mapBitmap.getWidth() * 1.15f, height / (float) mapBitmap.getHeight() * 1.18f);
            }
            int childWidth = Math.max(1, Math.round(LEVEL_VIEW_WIDTH * mapScale));
            int childHeight = Math.max(1, Math.round(LEVEL_VIEW_HEIGHT * mapScale));
            int childWidthSpec = MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY);
            int childHeightSpec = MeasureSpec.makeMeasureSpec(childHeight, MeasureSpec.EXACTLY);
            for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(childWidthSpec, childHeightSpec);
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            mapScale = Math.max(width / (float) mapBitmap.getWidth() * 1.15f, height / (float) mapBitmap.getHeight() * 1.18f);
            offsetX = width * .5f - houses[2][0] * mapScale;
            offsetY = height * .56f - houses[2][1] * mapScale;
            clampMap();
            requestLayout();
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            positionLevelViews();
        }

        private void positionLevelViews() {
            if (mapScale <= 0) return;
            int childWidth = Math.max(1, Math.round(LEVEL_VIEW_WIDTH * mapScale));
            int childHeight = Math.max(1, Math.round(LEVEL_VIEW_HEIGHT * mapScale));
            for (int i = 0; i < getChildCount(); i++) {
                int childLeft = Math.round(offsetX + (houses[i][0] - LEVEL_VIEW_WIDTH / 2f) * mapScale);
                int childTop = Math.round(offsetY + (houses[i][1] - 177f) * mapScale);
                getChildAt(i).layout(childLeft, childTop, childLeft + childWidth, childTop + childHeight);
            }
        }

        private void clampMap() {
            float scaledWidth = mapBitmap.getWidth() * mapScale;
            float scaledHeight = mapBitmap.getHeight() * mapScale;
            offsetX = scaledWidth <= getWidth() ? (getWidth() - scaledWidth) / 2f : Math.max(getWidth() - scaledWidth, Math.min(0, offsetX));
            offsetY = scaledHeight <= getHeight() ? (getHeight() - scaledHeight) / 2f : Math.max(getHeight() - scaledHeight, Math.min(0, offsetY));
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.drawColor(Color.rgb(112, 190, 77));
            canvas.save();
            canvas.translate(offsetX, offsetY);
            canvas.scale(mapScale, mapScale);
            canvas.drawBitmap(mapBitmap, 0, 0, paint);
            canvas.restore();
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = lastX = event.getX(); downY = lastY = event.getY(); moved = false;
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE && Math.hypot(event.getX() - downX, event.getY() - downY) > dp(8)) {
                moved = true; lastX = event.getX(); lastY = event.getY(); return true;
            }
            return false;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = lastX = event.getX(); downY = lastY = event.getY(); moved = false; return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = event.getX() - lastX, dy = event.getY() - lastY;
                if (Math.hypot(event.getX() - downX, event.getY() - downY) > dp(8)) moved = true;
                if (moved) {
                    offsetX += dx; offsetY += dy; lastX = event.getX(); lastY = event.getY();
                    clampMap(); positionLevelViews(); invalidate();
                }
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) return true;
            return true;
        }
    }

    private class LevelHouseView extends View {
        private final int level;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ColorMatrixColorFilter grayStarFilter;
        private boolean pressedDown;

        LevelHouseView(int level) {
            super(MainActivity.this);
            this.level = level;
            ColorMatrix grayscale = new ColorMatrix(); grayscale.setSaturation(0f);
            grayStarFilter = new ColorMatrixColorFilter(grayscale);
            setClickable(true);
            setFocusable(true);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setContentDescription("1-" + level);
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = getWidth() / 280f;
            canvas.save(); canvas.scale(scale, scale);
            float centerX = 140f;
            boolean current = level == 3;
            boolean unlocked = level <= 3;
            int earned = level == 1 ? 3 : level == 2 ? 2 : current ? level13Stars() : 0;

            if (current) {
                paint.setStyle(Paint.Style.FILL); paint.setColor(Color.argb(72, 255, 226, 92));
                paint.setShadowLayer(18, 0, 0, Color.argb(150, 255, 226, 92));
                canvas.drawCircle(centerX, 111, 70, paint); paint.clearShadowLayer();
            }

            drawHouseSprite(canvas, centerX, earned == 3);
            drawLevelStars(canvas, centerX, earned);

            String[] titles = {
                tr("三角形的边", "Triangle Sides", "Sisi Segitiga"), tr("认识直角", "Right Angles", "Sudut Siku-siku"),
                tr("勾股定理", "Pythagorean Theorem", "Teorema Pythagoras"), tr("求未知边", "Find a Side", "Mencari Sisi"),
                tr("实际应用", "Real-life Uses", "Penerapan Nyata"), tr("综合训练", "Mixed Practice", "Latihan Gabungan"),
                tr("单元挑战", "Unit Challenge", "Tantangan Unit")
            };
            int[] cardColors = {Color.rgb(215, 244, 194), Color.rgb(203, 237, 251), CORAL, Color.rgb(230, 217, 249), Color.rgb(255, 234, 168), Color.rgb(202, 239, 224), Color.rgb(255, 214, 230)};
            int[] badgeColors = {Color.rgb(79, 163, 76), Color.rgb(58, 157, 200), Color.rgb(224, 94, 69), Color.rgb(135, 103, 190), Color.rgb(220, 161, 34), Color.rgb(55, 158, 124), Color.rgb(207, 89, 137)};
            RectF card = new RectF(12, 166, 268, 232);
            Path tail = new Path(); tail.moveTo(126, card.top + 2); tail.lineTo(140, card.top - 17); tail.lineTo(154, card.top + 2); tail.close();
            paint.setColor(cardColors[level - 1]); paint.setShadowLayer(9, 0, 5, Color.argb(100, 31, 79, 34));
            canvas.drawPath(tail, paint); canvas.drawRoundRect(card, 28, 28, paint); paint.clearShadowLayer();
            paint.setColor(badgeColors[level - 1]); canvas.drawCircle(48, card.centerY(), 26, paint);
            paint.setTextAlign(Paint.Align.CENTER); paint.setColor(Color.WHITE); paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextSize(18);
            canvas.drawText("1-" + level, 48, card.centerY() + 7, paint);
            paint.setTextAlign(Paint.Align.LEFT); paint.setColor(current ? Color.WHITE : INK); paint.setTextSize(lang.equals("id") ? 16 : 19);
            canvas.drawText(titles[level - 1], 80, card.centerY() + 7, paint);

            if (current) {
                RectF currentPill = new RectF(79, 240, 201, 271); paint.setColor(Color.rgb(72, 148, 66)); canvas.drawRoundRect(currentPill, 16, 16, paint);
                paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(12); paint.setColor(Color.WHITE);
                canvas.drawText(tr("点我继续", "TAP TO PLAY", "KETUK UNTUK MAIN"), centerX, 261, paint);
            } else if (!unlocked) {
                RectF lockPill = new RectF(101, 240, 179, 270); paint.setColor(Color.argb(230, 74, 89, 75)); canvas.drawRoundRect(lockPill, 15, 15, paint);
                paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(12); paint.setColor(Color.WHITE); canvas.drawText("🔒", centerX, 261, paint);
            }
            canvas.restore();
        }

        private void drawHouseSprite(Canvas canvas, float centerX, boolean completed) {
            Bitmap sprite = houseSprite(completed);
            paint.setStyle(Paint.Style.FILL); paint.setFilterBitmap(true);
            paint.setShadowLayer(7, 0, 5, Color.argb(90, 35, 67, 31));
            canvas.drawBitmap(sprite, null, new RectF(centerX - 60, 45, centerX + 60, 177), paint);
            paint.clearShadowLayer();
        }

        private void drawLevelStars(Canvas canvas, float centerX, int earned) {
            Bitmap star = levelStarSprite();
            float size = 24f, gap = 4f, startX = centerX - (size * 3f + gap * 2f) / 2f;
            for (int index = 0; index < 3; index++) {
                boolean collected = index < earned;
                paint.setAlpha(collected ? 255 : 92);
                paint.setColorFilter(collected ? null : grayStarFilter);
                float left = startX + index * (size + gap);
                canvas.drawBitmap(star, null, new RectF(left, 17, left + size, 41), paint);
            }
            paint.setAlpha(255); paint.setColorFilter(null);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                pressedDown = true; animate().scaleX(.94f).scaleY(.94f).setDuration(90).start(); return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                if (pressedDown && event.getX() >= 0 && event.getX() <= getWidth() && event.getY() >= 0 && event.getY() <= getHeight()) performClick();
                pressedDown = false; return true;
            }
            if (event.getAction() == MotionEvent.ACTION_CANCEL) {
                pressedDown = false; animate().scaleX(1f).scaleY(1f).setDuration(130).start(); return true;
            }
            return true;
        }

        @Override public boolean performClick() { super.performClick(); return true; }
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
        root.removeAllViews();
        LinearLayout shell = column(); shell.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        ScrollView scroll = new ScrollView(this); LinearLayout content = column(); pad(content, 18, 18); scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1)); shell.addView(bottomNav(0)); root.addView(shell);

        int selectedGrade = Math.max(1, Math.min(9, prefs.getInt("current_grade", 3)));
        LinearLayout top = column();
        top.setBackground(rounded(Color.rgb(220, 244, 249), 24));
        top.setElevation(dp(2));
        pad(top, 14, 12);
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(-1, -2);
        topParams.setMargins(0, 0, 0, dp(16));
        top.setLayoutParams(topParams);
        LinearLayout topLine = row(); topLine.setGravity(Gravity.TOP | Gravity.CENTER_VERTICAL);
        ImageView monkey = new ImageView(this); loadAnimatedMonkey(monkey);
        monkey.setBackground(rounded(Color.argb(130, 255, 255, 255), 36));
        topLine.addView(monkey, new LinearLayout.LayoutParams(dp(86), dp(86)));
        LinearLayout greeting = column();
        greeting.addView(text(tr("你好，小知同学！ 👋", "Hello, Xiaozhi! 👋", "Halo, Xiaozhi! 👋"), 19, INK, true));
        greeting.setPadding(dp(8), dp(12), dp(4), 0);
        topLine.addView(greeting, new LinearLayout.LayoutParams(0, dp(76), 1));
        Spinner languageSpinner = new Spinner(this); String[] languageOptions = {"中文", "English", "Bahasa"};
        languageSpinner.setBackground(rounded(Color.rgb(226, 246, 220), 14));
        languageSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, languageOptions));
        languageSpinner.setSelection(lang.equals("en") ? 1 : lang.equals("id") ? 2 : 0, false);
        languageSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> { String next = position == 1 ? "en" : position == 2 ? "id" : "zh"; if (!next.equals(lang)) { lang = next; prefs.edit().putString("language", lang).apply(); showHome(); } }));
        topLine.addView(languageSpinner, new LinearLayout.LayoutParams(dp(105), dp(46)));
        top.addView(topLine);

        LinearLayout gradeRow = row();
        gradeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView streak = text(tr("🔥 连续学习 7 天", "🔥 7-day streak", "🔥 Belajar 7 hari"), 12, Color.rgb(211, 104, 54), true);
        streak.setBackground(rounded(Color.rgb(255, 239, 214), 13));
        pad(streak, 10, 7);
        gradeRow.addView(streak, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner gradeSpinner = new Spinner(this); gradeSpinner.setBackground(rounded(Color.rgb(226, 246, 220), 14));
        String[] grades = new String[9];
        for (int i = 0; i < 9; i++) grades[i] = tr((i + 1) + "年级 ▼", "Grade " + (i + 1) + " ▼", "Kelas " + (i + 1) + " ▼");
        gradeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, grades));
        gradeSpinner.setSelection(selectedGrade - 1, false);
        gradeSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> { int next = position + 1; if (next != prefs.getInt("current_grade", 3)) { prefs.edit().putInt("current_grade", next).apply(); showHome(); } }));
        gradeRow.addView(gradeSpinner, new LinearLayout.LayoutParams(dp(132), dp(48)));
        top.addView(gradeRow); content.addView(top);

        LinearLayout progress = card(); progress.setBackground(rounded(Color.rgb(255, 244, 205), 22)); pad(progress, 20, 19);
        LinearLayout progressTitle = row();
        progressTitle.addView(text(tr("🌟 今日学习进度", "🌟 Today's learning", "🌟 Belajar hari ini"), 14, Color.rgb(178, 118, 20), true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView percent = text("72% · " + tr("请继续加油！", "Keep it up!", "Tetap semangat!"), 13, INK, true); percent.setBackground(rounded(Color.WHITE, 12)); pad(percent, 10, 5); progressTitle.addView(percent);
        progress.addView(progressTitle);
        progress.addView(space(7));
        progress.addView(text(tr("数学学习到第 3 单元", "Math · Unit 3", "Matematika · Unit 3"), 22, INK, true));
        progress.addView(space(12));
        LinearLayout progressBar = row(); progressBar.setBackground(rounded(Color.argb(130, 255, 255, 255), 7));
        View progressDone = new View(this); progressDone.setBackground(rounded(Color.rgb(255, 187, 63), 7));
        progressBar.addView(progressDone, new LinearLayout.LayoutParams(0, dp(12), 72));
        progressBar.addView(new Space(this), new LinearLayout.LayoutParams(0, dp(12), 28));
        progress.addView(progressBar, new LinearLayout.LayoutParams(-1, dp(12)));
        progress.addView(space(12));
        TextView continueLink = text(tr("继续学习  →", "Continue learning  →", "Lanjut belajar  →"), 14, Color.WHITE, true);
        continueLink.setGravity(Gravity.CENTER); continueLink.setBackground(rounded(PURPLE, 14));
        continueLink.setOnClickListener(view -> showLesson()); continueLink.setPadding(0, dp(8), 0, dp(8)); progress.addView(continueLink, new LinearLayout.LayoutParams(-1, dp(44))); content.addView(progress);

        content.addView(space(8)); content.addView(text(tr("🍭 今日课程", "🍭 Today's courses", "🍭 Pelajaran hari ini"), 22, INK, true));
        content.addView(text(tr("小猴老师为你准备好啦", "Your monkey tutor picked these for you", "Guru monyet sudah menyiapkannya"), 13, MUTED, false)); content.addView(space(13));
        String[] primarySubjects = {tr("语文", "Chinese", "Bahasa Mandarin"), tr("数学", "Mathematics", "Matematika"), tr("英语", "English", "Bahasa Inggris")};
        String[] juniorSubjects = {tr("语文", "Chinese", "Bahasa Mandarin"), tr("数学", "Mathematics", "Matematika"), tr("英语", "English", "Bahasa Inggris"), tr("物理", "Physics", "Fisika"), tr("化学", "Chemistry", "Kimia"), tr("生物", "Biology", "Biologi"), tr("历史", "History", "Sejarah")};
        String[] subjects = selectedGrade <= 6 ? primarySubjects : juniorSubjects;
        String[] subjectIcons = {"📖", "🔢", "🔤", "⚡", "🧪", "🌱", "🏺"};
        int[] colors = {Color.rgb(255, 235, 215), Color.rgb(225, 246, 218), Color.rgb(216, 242, 252), Color.rgb(234, 228, 252), Color.rgb(255, 244, 195), Color.rgb(218, 245, 235), Color.rgb(255, 224, 224)};
        LinearLayout courseList = column(); pad(courseList, 2, 4);
        for (int i = 0; i < subjects.length; i++) {
            LinearLayout subjectCard = row(); subjectCard.setGravity(Gravity.CENTER_VERTICAL); subjectCard.setBackground(rounded(colors[i], 20)); pad(subjectCard, 18, 14);
            TextView subjectIcon = text(subjectIcons[i], 25, INK, false); subjectIcon.setGravity(Gravity.CENTER); subjectIcon.setBackground(rounded(Color.argb(145, 255, 255, 255), 15));
            subjectCard.addView(subjectIcon, new LinearLayout.LayoutParams(dp(46), dp(46)));
            Space subjectGap = new Space(this); subjectCard.addView(subjectGap, new LinearLayout.LayoutParams(dp(12), 1));
            TextView subjectName = text(subjects[i], 19, INK, true); subjectCard.addView(subjectName, new LinearLayout.LayoutParams(0, -2, 1));
            int lessons = i == 1 ? 2 : 1;
            TextView lessonCount = text(lessons + tr("课时", " lesson" + (lessons > 1 ? "s" : ""), " pelajaran"), 13, MUTED, true); lessonCount.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL); subjectCard.addView(lessonCount);
            final boolean math = i == 1; subjectCard.setOnClickListener(view -> { if (math) showGameMap(); else toast(tr("课程即将上线", "Course coming soon", "Pelajaran segera hadir")); });
            subjectCard.setElevation(dp(1));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, dp(78)); cardParams.setMargins(0, 0, 0, dp(11)); courseList.addView(subjectCard, cardParams);
        }
        content.addView(courseList, new LinearLayout.LayoutParams(-1, -2));
        content.addView(space(18));
    }

    private void showGameMap() {
        root.removeAllViews();
        FrameLayout mapScreen = new FrameLayout(this); mapScreen.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        InteractiveGameMap map = new InteractiveGameMap(); mapScreen.addView(map, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout topBar = row(); topBar.setGravity(Gravity.CENTER_VERTICAL); pad(topBar, 12, 8);
        Button back = button("‹", view -> showHome()); back.setTextSize(28); back.setTextColor(INK); back.setBackground(rounded(Color.argb(235, 255, 255, 255), 22));
        topBar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView mapTitle = text(tr("数学冒险地图", "Math Adventure Map", "Peta Petualangan Matematika"), 19, Color.WHITE, true);
        mapTitle.setShadowLayer(4, 1, 2, Color.rgb(26, 82, 35)); mapTitle.setPadding(dp(10), 0, 0, 0); topBar.addView(mapTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView totalStars = text("★ " + totalAdventureStars(), 18, INK, true); totalStars.setGravity(Gravity.CENTER); totalStars.setBackground(rounded(Color.argb(240, 255, 247, 203), 18)); pad(totalStars, 13, 8);
        topBar.addView(totalStars, new LinearLayout.LayoutParams(dp(82), dp(46)));
        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(-1, dp(70), Gravity.TOP); topParams.setMargins(dp(8), dp(8), dp(8), 0); mapScreen.addView(topBar, topParams);
        TextView dragHint = text(tr("拖动地图探索全部关卡", "Drag to explore the full map", "Geser untuk menjelajahi seluruh peta"), 11, INK, true);
        dragHint.setGravity(Gravity.CENTER); dragHint.setBackground(rounded(Color.argb(225, 255, 255, 255), 14)); pad(dragHint, 12, 7);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); hintParams.setMargins(0, 0, 0, dp(16)); mapScreen.addView(dragHint, hintParams);
        root.addView(mapScreen);
    }

    private void showLevelMission(int level) {
        int earned = level == 1 ? 3 : level == 2 ? 2 : level == 3 ? level13Stars() : 0;
        String[] titles = {
            tr("三角形的边", "Triangle Sides", "Sisi Segitiga"), tr("认识直角", "Right Angles", "Sudut Siku-siku"),
            tr("勾股定理", "Pythagorean Theorem", "Teorema Pythagoras"), tr("求未知边", "Find a Side", "Mencari Sisi"),
            tr("实际应用", "Real-life Uses", "Penerapan Nyata"), tr("综合训练", "Mixed Practice", "Latihan Gabungan"), tr("单元挑战", "Unit Challenge", "Tantangan Unit")
        };
        FrameLayout overlay = new FrameLayout(this); overlay.setBackgroundColor(Color.argb(100, 15, 38, 18)); overlay.setOnClickListener(view -> root.removeView(overlay));
        LinearLayout sheet = column(); sheet.setBackground(rounded(Color.WHITE, 26)); sheet.setElevation(dp(14)); pad(sheet, 22, 20); sheet.setOnClickListener(view -> {});
        LinearLayout heading = row();
        LinearLayout headingCopy = column(); headingCopy.addView(text("1-" + level + "  " + titles[level - 1], 22, INK, true)); headingCopy.addView(text(tr("三星关卡任务", "Three-star mission", "Misi tiga bintang"), 13, PURPLE, true)); heading.addView(headingCopy, new LinearLayout.LayoutParams(0, -2, 1));
        Button close = button("×", view -> root.removeView(overlay)); close.setTextSize(22); close.setTextColor(MUTED); close.setBackgroundColor(Color.TRANSPARENT); heading.addView(close, new LinearLayout.LayoutParams(dp(46), dp(46))); sheet.addView(heading); sheet.addView(space(12));
        String[] tasks = {tr("看完本关教学视频", "Finish the lesson video", "Selesaikan video pelajaran"), tr("向 AI 学习伙伴提问一次", "Ask your AI partner once", "Tanya partner AI satu kali"), tr("答对所有随堂练习", "Get every practice question right", "Jawab semua latihan dengan benar")};
        for (int i = 0; i < 3; i++) {
            boolean done = level == 3 ? level13MissionDone(i) : i < earned; LinearLayout task = row(); task.setBackground(rounded(done ? Color.rgb(229, 248, 222) : Color.rgb(246, 247, 244), 15)); pad(task, 12, 10);
            TextView star = text(done ? "★" : "☆", 22, done ? Color.rgb(255, 181, 25) : MUTED, true); task.addView(star, new LinearLayout.LayoutParams(dp(36), -2)); task.addView(text(tasks[i], 14, done ? INK : MUTED, done), new LinearLayout.LayoutParams(0, -2, 1));
            sheet.addView(task, new LinearLayout.LayoutParams(-1, dp(52))); sheet.addView(space(7));
        }
        sheet.addView(space(6));
        if (level == 3) sheet.addView(button(tr("进入 1-3 勾股定理 →", "Enter 1-3 Pythagorean Theorem →", "Masuk 1-3 Teorema Pythagoras →"), view -> showLesson()), new LinearLayout.LayoutParams(-1, dp(56)));
        else {
            TextView status = text(earned == 3 ? tr("本关已获得全部星星", "All stars collected", "Semua bintang terkumpul") : earned > 0 ? tr("继续努力，再拿一颗星！", "One more star to go!", "Satu bintang lagi!") : tr("完成前置关卡后解锁", "Complete earlier levels to unlock", "Selesaikan level sebelumnya untuk membuka"), 13, MUTED, true);
            status.setGravity(Gravity.CENTER); sheet.addView(status);
        }
        FrameLayout.LayoutParams sheetParams = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sheetParams.setMargins(dp(12), 0, dp(12), dp(12)); overlay.addView(sheet, sheetParams); root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showLesson() {
        LinearLayout content = page(tr("知识森林 · 视频营地", "Knowledge Forest · Video Camp", "Hutan Ilmu · Kemah Video"), true);
        TextView levelTag = text(tr("当前关卡  1-3", "CURRENT LEVEL  1-3", "LEVEL SAAT INI  1-3"), 12, PURPLE, true);
        levelTag.setBackground(rounded(Color.rgb(226, 246, 220), 15)); pad(levelTag, 12, 7);
        content.addView(levelTag, new LinearLayout.LayoutParams(-2, -2));
        content.addView(space(10));
        content.addView(text(tr("勾股定理", "Pythagorean Theorem", "Teorema Pythagoras"), 25, INK, true));
        content.addView(text(tr("跟着视频完成挑战，点亮这一关的三颗星", "Complete the challenges and light all three stars", "Selesaikan tantangan dan nyalakan tiga bintang"), 13, MUTED, false));
        content.addView(space(14));

        VideoView video = new VideoView(this);
        video.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.pythagorean_theorem));
        int subtitleRes = lang.equals("en") ? R.raw.pythagorean_theorem_en : lang.equals("id") ? R.raw.pythagorean_theorem_id : R.raw.pythagorean_theorem_zh;
        List<SubtitleCue> cues = loadSubtitles(subtitleRes);
        FrameLayout videoFrame = new FrameLayout(this);
        videoFrame.setBackground(rounded(Color.rgb(62, 130, 67), 20));
        videoFrame.setPadding(dp(3), dp(3), dp(3), dp(3));
        videoFrame.setElevation(dp(3));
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
        content.addView(videoFrame, new LinearLayout.LayoutParams(-1, dp(230)));
        content.addView(space(16));

        LinearLayout missionCard = card();
        missionCard.setBackground(rounded(Color.rgb(255, 248, 218), 22));
        LinearLayout missionHeading = row();
        LinearLayout missionCopy = column();
        missionCopy.addView(text(tr("三星探险任务", "Three-star adventure", "Petualangan tiga bintang"), 19, INK, true));
        missionCopy.addView(text(tr("每完成一项，地图上就会亮起一颗星", "Each task lights a star on the map", "Setiap tugas menyalakan satu bintang di peta"), 12, MUTED, false));
        missionHeading.addView(missionCopy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView missionProgress = text("", 15, INK, true);
        missionProgress.setGravity(Gravity.CENTER); missionProgress.setBackground(rounded(Color.WHITE, 15)); pad(missionProgress, 11, 7);
        missionHeading.addView(missionProgress, new LinearLayout.LayoutParams(dp(62), dp(40)));
        missionCard.addView(missionHeading); missionCard.addView(space(12));

        String[] missionNames = {
            tr("看完本关教学视频", "Finish the lesson video", "Selesaikan video pelajaran"),
            tr("向 AI 学习伙伴提问一次", "Ask your AI partner once", "Tanya partner AI satu kali"),
            tr("答对所有随堂练习", "Get every practice question right", "Jawab semua latihan dengan benar")
        };
        LinearLayout[] missionRows = new LinearLayout[3];
        TextView[] missionStars = new TextView[3];
        TextView[] missionLabels = new TextView[3];
        for (int i = 0; i < 3; i++) {
            LinearLayout missionRow = row(); pad(missionRow, 12, 9);
            TextView missionStar = text("☆", 24, MUTED, true);
            TextView missionLabel = text(missionNames[i], 14, MUTED, false);
            missionRow.addView(missionStar, new LinearLayout.LayoutParams(dp(39), -2));
            missionRow.addView(missionLabel, new LinearLayout.LayoutParams(0, -2, 1));
            missionCard.addView(missionRow, new LinearLayout.LayoutParams(-1, dp(52)));
            if (i < 2) missionCard.addView(space(7));
            missionRows[i] = missionRow; missionStars[i] = missionStar; missionLabels[i] = missionLabel;
        }
        Runnable refreshLessonMission = () -> {
            missionProgress.setText("★ " + level13Stars() + "/3");
            for (int i = 0; i < 3; i++) {
                boolean done = level13MissionDone(i);
                missionRows[i].setBackground(rounded(done ? Color.rgb(227, 247, 218) : Color.argb(165, 255, 255, 255), 15));
                missionStars[i].setText(done ? "★" : "☆");
                missionStars[i].setTextColor(done ? Color.rgb(255, 177, 18) : MUTED);
                missionLabels[i].setTextColor(done ? INK : MUTED);
                missionLabels[i].setTypeface(Typeface.DEFAULT, done ? Typeface.BOLD : Typeface.NORMAL);
            }
        };
        refreshLessonMission.run();
        content.addView(missionCard);

        video.setOnCompletionListener(mp -> {
            prefs.edit().putBoolean("level_1_3_video", true).apply();
            refreshLessonMission.run();
            toast(tr("视频看完啦，第一颗星已点亮！", "Video complete—your first star is lit!", "Video selesai—bintang pertama menyala!"));
        });

        LinearLayout tutor = card();
        tutor.setBackground(rounded(Color.rgb(222, 244, 251), 22));
        LinearLayout tutorHeading = row();
        ImageView tutorMonkey = new ImageView(this); loadAnimatedMonkey(tutorMonkey);
        tutorHeading.addView(tutorMonkey, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout tutorCopy = column(); tutorCopy.setPadding(dp(10), 0, 0, 0);
        tutorCopy.addView(text(tr("小猴 AI 学习伙伴", "Monkey AI Study Buddy", "Teman Belajar AI Monyet"), 18, INK, true));
        tutorCopy.addView(text(tr("哪里没听懂？现在就问我", "What is unclear? Ask me now", "Ada yang belum jelas? Tanya aku"), 13, MUTED, false));
        tutorHeading.addView(tutorCopy, new LinearLayout.LayoutParams(0, -2, 1)); tutor.addView(tutorHeading); tutor.addView(space(10));
        EditText input = new EditText(this); input.setHint(tr("例如：为什么要平方？", "For example: Why do we square?", "Contoh: Mengapa harus dikuadratkan?"));
        input.setSingleLine(false); input.setTextColor(INK); input.setHintTextColor(MUTED); input.setBackground(rounded(Color.WHITE, 15)); pad(input, 13, 9);
        tutor.addView(input, new LinearLayout.LayoutParams(-1, dp(58))); tutor.addView(space(9));
        TextView tutorReply = text(tr("记住：勾股定理只适用于直角三角形。a² + b² = c²，其中 c 是斜边。", "Remember: the theorem applies only to right triangles. a² + b² = c², where c is the hypotenuse.", "Ingat: teorema ini hanya berlaku pada segitiga siku-siku. a² + b² = c², dan c adalah sisi miring."), 13, INK, false);
        tutorReply.setBackground(rounded(Color.WHITE, 14)); pad(tutorReply, 12, 10); tutorReply.setVisibility(View.GONE);
        tutor.addView(button(tr("问问小猴伙伴", "Ask my study buddy", "Tanya teman belajarku"), view -> {
            if (input.getText().toString().trim().isEmpty()) {
                toast(tr("先写下你的问题吧", "Type a question first", "Tulis pertanyaanmu dulu"));
                return;
            }
            prefs.edit().putBoolean("level_1_3_ai", true).apply();
            tutorReply.setVisibility(View.VISIBLE); refreshLessonMission.run();
            toast(tr("提问完成，第二颗星已更新！", "Question asked—your star is updated!", "Pertanyaan terkirim—bintangmu diperbarui!"));
        }), new LinearLayout.LayoutParams(-1, dp(52)));
        tutor.addView(space(9)); tutor.addView(tutorReply);
        content.addView(tutor);

        Button quizButton = button(tr("去完成随堂练习  →", "Start practice  →", "Mulai latihan  →"), view -> startQuiz());
        quizButton.setTextSize(16); content.addView(quizButton, new LinearLayout.LayoutParams(-1, dp(58)));
        content.addView(space(18));
    }

    private void startQuiz(){quizIndex=0;quizScore=0;showQuestion();}
    private void showQuestion(){
        LinearLayout content=page(tr("课后测验","Lesson Quiz","Kuis Pelajaran"),true); String[] q=question(quizIndex);
        content.addView(text(tr("第 ","Question ","Soal ")+(quizIndex+1)+" / 3",14,PURPLE,true)); content.addView(space(10)); content.addView(text(q[0],20,INK,true)); content.addView(space(16));
        for(int i=1;i<=4;i++){final int answer=i;Button option=button((char)('A'+i-1)+"  "+q[i],v->answer(answer,Integer.parseInt(q[5]),q[0]));option.setTextColor(INK);option.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(58));lp.setMargins(0,0,0,dp(9));content.addView(option,lp);}
    }
    private void answer(int selected,int correct,String question){if(selected==correct)quizScore++;else{String old=prefs.getString("mistakes","");if(!old.contains(question))prefs.edit().putString("mistakes",old+question+"\n").apply();}quizIndex++;if(quizIndex<3)showQuestion();else showResult();}
    private void showResult() {
        boolean perfect = quizScore == 3;
        if (perfect) prefs.edit().putBoolean("level_1_3_practice", true).apply();
        LinearLayout content = page(tr("测试结果", "Quiz Result", "Hasil Kuis"), true);
        content.setGravity(Gravity.CENTER_HORIZONTAL); content.addView(space(28));
        TextView rewardStar = text(perfect ? "★" : "☆", 62, perfect ? Color.rgb(255, 177, 18) : MUTED, true); rewardStar.setGravity(Gravity.CENTER); content.addView(rewardStar);
        content.addView(text(quizScore + " / 3", 42, perfect ? PURPLE : CORAL, true));
        TextView resultTitle = text(perfect ? tr("太棒了，第三颗星点亮！", "Amazing—the third star is lit!", "Hebat—bintang ketiga menyala!") : tr("差一点就能点亮练习星", "Almost there—try for the practice star", "Sedikit lagi untuk bintang latihan"), 19, INK, true);
        resultTitle.setGravity(Gravity.CENTER); content.addView(resultTitle); content.addView(space(8));
        TextView resultHint = text(perfect ? tr("1-3 关卡进度已经同步到冒险地图", "Level 1-3 is now updated on the adventure map", "Progres level 1-3 sudah diperbarui di peta") : tr("错题已加入错题本，复习后再挑战一次吧", "Mistakes were saved. Review and try once more", "Jawaban salah tersimpan. Pelajari lalu coba lagi"), 14, MUTED, false);
        resultHint.setGravity(Gravity.CENTER); content.addView(resultHint); content.addView(space(24));
        content.addView(button(tr("返回冒险地图", "Back to adventure map", "Kembali ke peta petualangan"), view -> showGameMap()), new LinearLayout.LayoutParams(-1, dp(56)));
        content.addView(space(10));
        Button mistakes = button(tr("查看错题本", "View mistakes", "Lihat soal salah"), view -> showMistakes());
        mistakes.setTextColor(PURPLE); mistakes.setBackground(rounded(Color.rgb(229, 248, 222), 14));
        content.addView(mistakes, new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private void showCommunity() {
        LinearLayout content = page(tr("学习社区", "Learning Community", "Komunitas Belajar"), false, 2);

        LinearLayout welcome = row();
        welcome.setGravity(Gravity.CENTER_VERTICAL);
        welcome.setBackground(rounded(Color.rgb(225, 246, 218), 22));
        pad(welcome, 16, 14);
        ImageView mascot = new ImageView(this);
        loadAnimatedMonkey(mascot);
        welcome.addView(mascot, new LinearLayout.LayoutParams(dp(76), dp(76)));
        LinearLayout welcomeCopy = column();
        welcomeCopy.setPadding(dp(12), 0, 0, 0);
        welcomeCopy.addView(text(tr("一起学习，一起进步！", "Learn and grow together!", "Belajar dan berkembang bersama!"), 18, INK, true));
        welcomeCopy.addView(text(tr("分享你的新发现，为同学加油吧", "Share discoveries and cheer on friends", "Bagikan penemuan dan dukung teman"), 13, MUTED, false));
        welcome.addView(welcomeCopy, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(welcome);

        LinearLayout topic = card();
        topic.setBackground(rounded(Color.rgb(255, 244, 205), 20));
        topic.addView(text(tr("✨ 每日话题", "✨ Daily topic", "✨ Topik harian"), 13, Color.rgb(190, 126, 18), true));
        topic.addView(space(6));
        topic.addView(text(tr("你今天学会了什么新知识？", "What new thing did you learn today?", "Hal baru apa yang kamu pelajari hari ini?"), 18, INK, true));
        topic.addView(space(10));
        Button join = button(tr("参与讨论", "Join the discussion", "Ikut berdiskusi"), view -> showCreatePost());
        topic.addView(join, new LinearLayout.LayoutParams(-1, dp(48)));
        content.addView(topic);

        LinearLayout section = row();
        section.addView(text(tr("同学动态", "Classmate posts", "Kabar teman"), 20, INK, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView safe = text(tr("友善交流 ♡", "Be kind ♡", "Tetap ramah ♡"), 12, PURPLE, true);
        section.addView(safe);
        content.addView(section);
        content.addView(space(12));

        content.addView(communityPost(
            "🐰", tr("米米同学", "Mimi", "Mimi"), tr("3分钟前", "3 min ago", "3 menit lalu"),
            tr("我终于会用勾股定理求斜边啦！原来先把两条直角边平方再相加就可以。", "I can finally use the Pythagorean theorem to find the hypotenuse!", "Akhirnya aku bisa memakai teorema Pythagoras untuk mencari sisi miring!"),
            tr("数学", "Math", "Matematika"), 18, Color.rgb(255, 231, 221)
        ));
        content.addView(communityPost(
            "🦊", tr("小橙同学", "Orange", "Orange"), tr("28分钟前", "28 min ago", "28 menit lalu"),
            tr("今天连续学习了 20 分钟，拿到了三颗星！继续加油～", "I studied for 20 minutes and earned three stars today!", "Hari ini aku belajar 20 menit dan mendapat tiga bintang!"),
            tr("学习打卡", "Study check-in", "Catatan belajar"), 26, Color.rgb(226, 240, 255)
        ));
        content.addView(communityPost(
            "🐼", tr("团团同学", "Tuantuan", "Tuantuan"), tr("1小时前", "1 hour ago", "1 jam lalu"),
            tr("分享一个记忆小技巧：把重要公式写在彩色卡片上，每天看一遍。", "Tip: write important formulas on colorful cards and review them daily.", "Tips: tulis rumus penting di kartu warna-warni dan lihat setiap hari."),
            tr("学习妙招", "Study tip", "Tips belajar"), 31, Color.rgb(232, 246, 218)
        ));

        Button publish = button(tr("＋ 发布学习动态", "＋ Share a learning post", "＋ Bagikan kabar belajar"), view -> showCreatePost());
        publish.setTextSize(16);
        content.addView(publish, new LinearLayout.LayoutParams(-1, dp(56)));
        content.addView(space(18));
    }

    private View communityPost(String avatar, String name, String time, String body, String tag, int likes, int avatarColor) {
        LinearLayout post = card();
        LinearLayout author = row();
        TextView avatarView = text(avatar, 27, INK, false);
        avatarView.setGravity(Gravity.CENTER);
        avatarView.setBackground(rounded(avatarColor, 22));
        author.addView(avatarView, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout identity = column(); identity.setPadding(dp(11), 0, 0, 0);
        identity.addView(text(name, 16, INK, true));
        identity.addView(text(time, 11, MUTED, false));
        author.addView(identity, new LinearLayout.LayoutParams(0, -2, 1));
        TextView tagView = text("# " + tag, 11, PURPLE, true);
        tagView.setBackground(rounded(Color.rgb(229, 248, 222), 12));
        pad(tagView, 9, 5);
        author.addView(tagView);
        post.addView(author);
        post.addView(space(13));
        post.addView(text(body, 15, INK, false));
        post.addView(space(13));
        LinearLayout actions = row();
        TextView like = text("♡  " + likes, 14, MUTED, true);
        like.setPadding(dp(4), dp(7), dp(18), dp(7));
        final boolean[] liked = {false};
        like.setOnClickListener(view -> {
            liked[0] = !liked[0];
            like.setText((liked[0] ? "♥  " : "♡  ") + (likes + (liked[0] ? 1 : 0)));
            like.setTextColor(liked[0] ? CORAL : MUTED);
        });
        actions.addView(like);
        TextView reply = text(tr("💬  鼓励一下", "💬  Encourage", "💬  Beri semangat"), 13, MUTED, true);
        reply.setPadding(dp(8), dp(7), dp(8), dp(7));
        reply.setOnClickListener(view -> toast(tr("已送出一份鼓励 🌟", "Encouragement sent 🌟", "Semangat terkirim 🌟")));
        actions.addView(reply);
        post.addView(actions);
        return post;
    }

    private void showCreatePost() {
        LinearLayout content = page(tr("发布学习动态", "Share a post", "Bagikan kabar"), true);
        LinearLayout composer = card();
        composer.addView(text(tr("今天有什么学习收获？", "What did you learn today?", "Apa yang kamu pelajari hari ini?"), 19, INK, true));
        composer.addView(space(12));
        EditText input = new EditText(this);
        input.setHint(tr("写下新知识、学习心得或想问的问题……", "Share a discovery, reflection, or question…", "Bagikan penemuan, refleksi, atau pertanyaan…"));
        input.setTextSize(15); input.setTextColor(INK); input.setHintTextColor(MUTED);
        input.setGravity(Gravity.TOP); input.setBackground(rounded(Color.rgb(247, 251, 245), 15)); pad(input, 13, 13);
        composer.addView(input, new LinearLayout.LayoutParams(-1, dp(150)));
        composer.addView(space(10));
        composer.addView(text(tr("🌱 请友善交流，不分享个人隐私", "🌱 Be kind and protect your privacy", "🌱 Tetap ramah dan jaga privasi"), 12, MUTED, false));
        content.addView(composer);
        Button submit = button(tr("发布", "Post", "Kirim"), view -> {
            if (input.getText().toString().trim().isEmpty()) {
                toast(tr("先写一点内容吧", "Write something first", "Tulis sesuatu dulu"));
                return;
            }
            toast(tr("发布成功，感谢你的分享！", "Posted—thanks for sharing!", "Berhasil dikirim, terima kasih!"));
            showCommunity();
        });
        submit.setTextSize(16);
        content.addView(submit, new LinearLayout.LayoutParams(-1, dp(56)));
    }

    private void showPlan() { showPlan(0); }

    private void showPlan(int monthOffset) {
        LinearLayout content = page(tr("学习计划", "Learning Plan", "Rencana Belajar"), false, 1);
        Calendar shownMonth = Calendar.getInstance();
        shownMonth.set(Calendar.DAY_OF_MONTH, 1);
        shownMonth.add(Calendar.MONTH, monthOffset);

        LinearLayout calendarCard = card();
        LinearLayout monthHeader = row();
        Button previous = button("‹", view -> showPlan(monthOffset - 1));
        previous.setTextColor(PURPLE);
        previous.setTextSize(25);
        previous.setBackgroundColor(Color.TRANSPARENT);
        monthHeader.addView(previous, new LinearLayout.LayoutParams(dp(48), dp(48)));
        Locale locale = lang.equals("en") ? Locale.ENGLISH : lang.equals("id") ? new Locale("id", "ID") : Locale.CHINA;
        String monthLabel = new SimpleDateFormat(lang.equals("zh") ? "yyyy年 M月" : "MMMM yyyy", locale).format(shownMonth.getTime());
        TextView monthTitle = text(monthLabel, 20, INK, true);
        monthTitle.setGravity(Gravity.CENTER);
        monthHeader.addView(monthTitle, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button next = button("›", view -> showPlan(monthOffset + 1));
        next.setTextColor(PURPLE);
        next.setTextSize(25);
        next.setBackgroundColor(Color.TRANSPARENT);
        monthHeader.addView(next, new LinearLayout.LayoutParams(dp(48), dp(48)));
        calendarCard.addView(monthHeader);

        GridLayout calendar = new GridLayout(this);
        calendar.setColumnCount(7);
        String[] weekdays = {
            tr("一", "Mon", "Sen"), tr("二", "Tue", "Sel"), tr("三", "Wed", "Rab"),
            tr("四", "Thu", "Kam"), tr("五", "Fri", "Jum"), tr("六", "Sat", "Sab"), tr("日", "Sun", "Min")
        };
        for (String weekday : weekdays) {
            TextView label = text(weekday, 12, MUTED, true);
            label.setGravity(Gravity.CENTER);
            calendar.addView(label, calendarCellParams(dp(36)));
        }
        int leadingBlanks = (shownMonth.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;
        for (int blank = 0; blank < leadingBlanks; blank++) calendar.addView(new Space(this), calendarCellParams(dp(46)));
        int maxDay = shownMonth.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar today = Calendar.getInstance();
        for (int day = 1; day <= maxDay; day++) {
            TextView date = text(String.valueOf(day), 14, INK, false);
            date.setGravity(Gravity.CENTER);
            boolean isToday = shownMonth.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && shownMonth.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                && day == today.get(Calendar.DAY_OF_MONTH);
            if (isToday) {
                date.setTextColor(Color.WHITE);
                date.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                date.setBackground(rounded(PURPLE, 18));
            }
            calendar.addView(date, calendarCellParams(dp(46)));
        }
        calendarCard.addView(calendar, new LinearLayout.LayoutParams(-1, -2));
        content.addView(calendarCard);

        content.addView(text(tr("今日安排", "Today's plan", "Rencana hari ini"), 17, INK, true));
        content.addView(space(10));
        LinearLayout lesson = card();
        lesson.addView(text(tr("数学 · 勾股定理", "Math · Pythagorean theorem", "Matematika · Teorema Pythagoras"), 17, INK, true));
        lesson.addView(text(tr("完成教学视频和随堂练习", "Complete the lesson video and practice", "Selesaikan video pelajaran dan latihan"), 13, MUTED, false));
        content.addView(lesson);
    }

    private GridLayout.LayoutParams calendarCellParams(int height) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = height;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        return params;
    }

    private void showLearning() {
        LinearLayout content = page(tr("我的", "Me", "Saya"), false, 3);
        content.addView(text(tr("学习服务", "Learning services", "Layanan belajar"), 14, MUTED, true));
        content.addView(space(10));
        content.addView(profileEntry(
            "¥",
            tr("充值中心", "Top-up Center", "Pusat Isi Ulang"),
            tr("购买学习币，解锁更多 AI 辅导服务", "Buy learning coins for more AI tutoring", "Beli koin belajar untuk layanan AI lainnya"),
            SUNNY,
            this::showRechargeCenter
        ));
        content.addView(profileEntry(
            "✓",
            tr("学习回顾", "Learning Review", "Tinjauan Belajar"),
            tr("查看学习成绩、掌握情况和复习进度", "Review scores, mastery, and progress", "Lihat nilai, penguasaan, dan progres"),
            SKY,
            this::showLearningReview
        ));
    }

    private View profileEntry(String symbol, String title, String subtitle, int accent, Runnable action) {
        LinearLayout entry = card();
        entry.setOrientation(LinearLayout.HORIZONTAL);
        entry.setGravity(Gravity.CENTER_VERTICAL);
        entry.setOnClickListener(view -> action.run());
        TextView icon = text(symbol, 25, INK, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(rounded(accent, 16));
        entry.addView(icon, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout copy = column();
        copy.setPadding(dp(14), 0, dp(8), 0);
        copy.addView(text(title, 18, INK, true));
        copy.addView(text(subtitle, 12, MUTED, false));
        entry.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        entry.addView(text("›", 30, MUTED, false));
        return entry;
    }

    private void showRechargeCenter() {
        LinearLayout content = page(tr("充值中心", "Top-up Center", "Pusat Isi Ulang"), true);
        LinearLayout balance = card();
        balance.setBackground(rounded(Color.rgb(255, 247, 220), 18));
        balance.addView(text(tr("学习币余额", "Learning coin balance", "Saldo koin belajar"), 13, MUTED, true));
        balance.addView(text("120", 38, INK, true));
        balance.addView(text(tr("学习币可用于 AI 问答和专项练习", "Use coins for AI Q&A and focused practice", "Gunakan koin untuk tanya jawab AI dan latihan"), 13, MUTED, false));
        content.addView(balance);
        content.addView(text(tr("选择充值套餐", "Choose a top-up package", "Pilih paket isi ulang"), 17, INK, true));
        content.addView(space(12));
        String[] packages = {"100 " + tr("学习币 · ¥6", "coins · ¥6", "koin · ¥6"), "300 " + tr("学习币 · ¥15", "coins · ¥15", "koin · ¥15"), "680 " + tr("学习币 · ¥30", "coins · ¥30", "koin · ¥30")};
        for (String item : packages) {
            Button option = button(item, view -> toast(tr("支付功能即将上线", "Payments are coming soon", "Pembayaran segera hadir")));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(56));
            params.setMargins(0, 0, 0, dp(10));
            content.addView(option, params);
        }
    }

    private void showLearningReview() {
        LinearLayout content = page(tr("学习回顾", "Learning Review", "Tinjauan Belajar"), true);
        LinearLayout grade = card();
        grade.addView(text("A+", 42, PURPLE, true));
        grade.addView(text(tr("综合得分 92 · 表现优秀", "Score 92 · Excellent", "Skor 92 · Sangat baik"), 16, INK, true));
        content.addView(grade);
        String[] subjects = {
            tr("数学 · 已掌握 3 个知识点", "Math · 3 topics mastered", "Matematika · 3 topik dikuasai"),
            tr("语文 · 尚未学习", "Chinese · Not started", "Bahasa Mandarin · Belum dimulai"),
            tr("英语 · 尚未学习", "English · Not started", "Bahasa Inggris · Belum dimulai"),
            tr("物理 · 尚未学习", "Physics · Not started", "Fisika · Belum dimulai")
        };
        for (String subject : subjects) {
            LinearLayout item = card();
            item.addView(text(subject, 16, INK, true));
            content.addView(item);
        }
    }
    private void showMistakes(){LinearLayout content=page(tr("错题本","Mistakes","Soal Salah"),false);String saved=prefs.getString("mistakes","");if(saved.isEmpty()){content.addView(space(60));content.addView(text(tr("还没有错题 🎉","No mistakes yet 🎉","Belum ada soal salah 🎉"),22,INK,true));content.addView(text(tr("完成测验后，答错的题会自动收录在这里。","Wrong quiz answers will appear here.","Jawaban kuis yang salah akan muncul di sini."),14,MUTED,false));}else{for(String question:saved.split("\n")){if(question.isEmpty())continue;LinearLayout c=card();c.addView(text(question,16,INK,true));c.addView(text(tr("勾股定理 · 待复习","Pythagorean theorem · Review needed","Teorema Pythagoras · Perlu ditinjau"),12,Color.rgb(230,112,80),true));content.addView(c);}content.addView(button(tr("清空错题","Clear mistakes","Hapus semua"),v->{prefs.edit().remove("mistakes").apply();showMistakes();}));}}
    private void toast(String message){android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();}
}
