package com.hitutor.app;

import android.app.Activity;
import android.content.Intent;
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
import android.provider.MediaStore;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.io.BufferedReader;
import java.io.InputStream;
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
    private static final int REQUEST_CAPTURE_QUESTION = 3001;
    private static final int REQUEST_PICK_QUESTION = 3002;
    private static final int MAX_FOREST_HEARTS = 5;
    private static final int INITIAL_FOREST_STARS = 128;
    private FrameLayout root;
    private SharedPreferences prefs;
    private String lang = "zh";
    private int quizIndex = 0;
    private int quizScore = 0;
    private Bitmap colorHouseSprite;
    private Bitmap grayHouseSprite;
    private Bitmap levelStarSprite;
    private InteractiveGameMap activeForestMap;
    private TextView forestStarCounter;
    private TextView forestHeartCounter;
    private TextView forestProgressText;
    private TextView forestPageDots;
    private Bitmap questionPhotoBitmap;
    private ImageView questionPhotoPreview;
    private TextView questionPhotoAnswer;
    private EditText questionPhotoPrompt;
    private Button questionPhotoSubmit;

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

    private class LearningProgressRing extends View {
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        LearningProgressRing() { super(MainActivity.this); }

        @Override protected void onDraw(Canvas canvas) {
            float centerX = getWidth() / 2f, centerY = getHeight() / 2f;
            float stroke = dp(10), radius = Math.min(getWidth(), getHeight()) / 2f - stroke;
            RectF oval = new RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
            ringPaint.setStyle(Paint.Style.STROKE); ringPaint.setStrokeWidth(stroke); ringPaint.setStrokeCap(Paint.Cap.ROUND);
            ringPaint.setColor(Color.rgb(255, 235, 174)); canvas.drawArc(oval, 0, 360, false, ringPaint);
            ringPaint.setColor(Color.rgb(255, 190, 36)); canvas.drawArc(oval, -90, 259.2f, false, ringPaint);

            labelPaint.setTextAlign(Paint.Align.CENTER); labelPaint.setTypeface(Typeface.DEFAULT_BOLD); labelPaint.setColor(Color.rgb(116, 75, 10));
            labelPaint.setTextSize(dp(27)); canvas.drawText("72%", centerX, centerY + dp(3), labelPaint);
            labelPaint.setTextSize(dp(11)); labelPaint.setColor(INK);
            canvas.drawText(tr("请继续加油！", "Keep it up!", "Semangat!"), centerX, centerY + dp(24), labelPaint);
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

    private GradientDrawable gradient(int startColor, int endColor, int radius) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startColor, endColor});
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this); b.setText(label); b.setTextSize(14); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackground(rounded(PURPLE, 14)); b.setOnClickListener(action); pad(b, 14, 6); return b;
    }

    private ArrayAdapter<String> compactSpinnerAdapter(String[] values, int iconRes) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, values) {
            private TextView style(TextView view, boolean dropdown) {
                view.setTextSize(dropdown ? 15 : 14);
                view.setTextColor(INK); view.setSingleLine(true); view.setGravity(Gravity.CENTER_VERTICAL);
                Drawable icon = getDrawable(iconRes).mutate(); icon.setBounds(0, 0, dp(14), dp(14));
                view.setCompoundDrawablesRelative(icon, null, null, null); view.setCompoundDrawablePadding(dp(5));
                view.setPadding(dp(dropdown ? 14 : 9), dropdown ? dp(10) : 0, dp(7), dropdown ? dp(10) : 0);
                return view;
            }

            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return style((TextView) super.getView(position, convertView, parent), false);
            }

            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                return style((TextView) super.getDropDownView(position, convertView, parent), true);
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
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
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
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
        FrameLayout dock = new FrameLayout(this); dock.setClipChildren(false); dock.setClipToPadding(false);
        dock.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(108)));
        LinearLayout nav = row(); nav.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); nav.setBackground(rounded(Color.WHITE, 26)); pad(nav, 7, 6); nav.setElevation(dp(6));
        nav.setClipChildren(false); nav.setClipToPadding(false);
        nav.addView(navItem(R.drawable.ic_home, tr("学习", "Learn", "Belajar"), activeNav == 0, this::showHome), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(navItem(R.drawable.ic_calendar, tr("计划", "Plan", "Rencana"), activeNav == 1, this::showPlan), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(scanNavItem(), new LinearLayout.LayoutParams(0, dp(84), 1.15f));
        nav.addView(navItem(R.drawable.ic_community, tr("社区", "Community", "Komunitas"), activeNav == 2, this::showCommunity), new LinearLayout.LayoutParams(0, dp(62), 1));
        nav.addView(navItem(R.drawable.ic_person, tr("我的", "Me", "Saya"), activeNav == 3, this::showLearning), new LinearLayout.LayoutParams(0, dp(62), 1));
        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(-1, dp(76), Gravity.BOTTOM);
        navParams.setMargins(dp(14), 0, dp(14), dp(8)); dock.addView(nav, navParams);
        return dock;
    }

    private View scanNavItem() {
        FrameLayout item = new FrameLayout(this); item.setClipChildren(false); item.setClipToPadding(false);
        item.setOnClickListener(view -> showPhotoQuestion());
        FrameLayout camera = new FrameLayout(this);
        camera.setBackground(gradient(Color.rgb(255, 152, 48), Color.rgb(255, 91, 58), 20));
        camera.setElevation(dp(10)); camera.setPadding(dp(13), dp(13), dp(13), dp(13));
        ImageView icon = new ImageView(this); icon.setImageResource(R.drawable.ic_scan_camera); icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        camera.addView(icon, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams cameraParams = new FrameLayout.LayoutParams(dp(66), dp(66), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        item.addView(camera, cameraParams);
        TextView label = text(tr("扫描", "Scan", "Pindai"), 11, INK, true); label.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams labelParams = new FrameLayout.LayoutParams(-1, dp(22), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        labelParams.bottomMargin = dp(1); item.addView(label, labelParams);
        return item;
    }

    private View navItem(int iconRes, String label, boolean active, Runnable action) {
        LinearLayout item = column(); item.setGravity(Gravity.CENTER); item.setOnClickListener(view -> action.run());
        if (active) item.setBackground(rounded(Color.rgb(232, 249, 229), 24));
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

    private int forestStars() { return prefs.getInt("forest_currency", INITIAL_FOREST_STARS); }

    private int forestHearts() { return prefs.getInt("forest_hearts", MAX_FOREST_HEARTS); }

    private int levelStars(int level) {
        if (level == 1 || level == 2) return prefs.getInt("level_1_" + level + "_stars", 3);
        if (level == 3) return level13Stars();
        return prefs.getInt("level_1_" + level + "_stars", 0);
    }

    private boolean levelUnlocked(int level) { return level == 1 || levelStars(level - 1) == 3; }

    private int currentForestLevel() {
        for (int level = 1; level <= 7; level++) if (levelStars(level) < 3) return level;
        return 7;
    }

    private int chapterEarnedStars() {
        int stars = 0;
        for (int level = 1; level <= 7; level++) stars += levelStars(level);
        return stars;
    }

    private int chapterCompletionPercent() { return chapterEarnedStars() * 100 / 21; }

    private int completedForestLevels() {
        int completed = 0;
        for (int level = 1; level <= 7; level++) if (levelStars(level) == 3) completed++;
        return completed;
    }

    private int totalAdventureStars() { return forestStars(); }

    private boolean completeLevel13Mission(String key) {
        if (prefs.getBoolean(key, false)) return false;
        prefs.edit().putBoolean(key, true).putInt("forest_currency", forestStars() + 1).apply();
        refreshForestHud();
        return true;
    }

    private void spendForestHeart() {
        prefs.edit().putInt("forest_hearts", Math.max(0, forestHearts() - 1)).apply();
        refreshForestHud();
    }

    private void refreshForestHud() {
        if (forestStarCounter != null) forestStarCounter.setText("★ " + forestStars() + "  +");
        if (forestHeartCounter != null) forestHeartCounter.setText("♥ " + forestHearts() + "  +");
        if (forestProgressText != null) forestProgressText.setText(tr("第 1 章  ·  完成 ", "Chapter 1  ·  ", "Bab 1  ·  ") + chapterCompletionPercent() + "%");
        if (activeForestMap != null) {
            for (int i = 0; i < activeForestMap.getChildCount(); i++) activeForestMap.getChildAt(i).invalidate();
            activeForestMap.invalidate();
        }
    }

    private Bitmap houseSprite(boolean completed) {
        if (completed && colorHouseSprite == null) colorHouseSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_house_color));
        if (!completed && grayHouseSprite == null) grayHouseSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_house_gray));
        return completed ? colorHouseSprite : grayHouseSprite;
    }

    private Bitmap levelStarSprite() {
        if (levelStarSprite == null) levelStarSprite = removeExteriorWhite(BitmapFactory.decodeResource(getResources(), R.drawable.level_star));
        return levelStarSprite;
    }

    private Bitmap decodeUnscaledBitmap(int resourceId) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        return BitmapFactory.decodeResource(getResources(), resourceId, options);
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
        private final Bitmap mapBitmap = decodeUnscaledBitmap(R.drawable.game_map_full);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        // Map-space coordinates follow the winding road from the beach to the mountain.
        private final float[][] houses = {
            {140, 485},  // road entrance by the beach
            {350, 410},  // upper-left bend
            {510, 485},  // descending bend
            {625, 635},  // lower-left bend
            {825, 675},  // bottom of the loop
            {1040, 535}, // climbing toward the mountain
            {1260, 355}  // upper-right chapter finish
        };
        private final float[] chest = {835, 805};
        private static final int LEVEL_VIEW_WIDTH = 260;
        private static final int LEVEL_VIEW_HEIGHT = 280;
        private static final int CHEST_VIEW_WIDTH = 180;
        private static final int CHEST_VIEW_HEIGHT = 190;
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
                house.setOnClickListener(view -> showLevelMission(((LevelHouseView) view).level));
                addView(house);
            }
            RewardChestView rewardChest = new RewardChestView();
            rewardChest.setOnClickListener(view -> showTreasureReward());
            addView(rewardChest);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            setMeasuredDimension(width, height);
            if (mapScale <= 0 && width > 0 && height > 0) {
                mapScale = Math.max(width / (float) mapBitmap.getWidth() * 1.05f, height / (float) mapBitmap.getHeight());
            }
            int levelWidthSpec = MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(LEVEL_VIEW_WIDTH * mapScale)), MeasureSpec.EXACTLY);
            int levelHeightSpec = MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(LEVEL_VIEW_HEIGHT * mapScale)), MeasureSpec.EXACTLY);
            for (int i = 0; i < houses.length; i++) getChildAt(i).measure(levelWidthSpec, levelHeightSpec);
            getChildAt(houses.length).measure(
                MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(CHEST_VIEW_WIDTH * mapScale)), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(CHEST_VIEW_HEIGHT * mapScale)), MeasureSpec.EXACTLY));
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            mapScale = Math.max(width / (float) mapBitmap.getWidth() * 1.05f, height / (float) mapBitmap.getHeight());
            int currentIndex = Math.max(0, Math.min(houses.length - 1, currentForestLevel() - 1));
            int routeContextIndex = Math.max(0, currentIndex - 1);
            offsetX = width * .5f - houses[routeContextIndex][0] * mapScale;
            offsetY = height * .54f - houses[currentIndex][1] * mapScale;
            clampMap();
            updatePageIndicator();
            requestLayout();
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) { positionLevelViews(); }

        private void positionLevelViews() {
            if (mapScale <= 0) return;
            int childWidth = Math.max(1, Math.round(LEVEL_VIEW_WIDTH * mapScale));
            int childHeight = Math.max(1, Math.round(LEVEL_VIEW_HEIGHT * mapScale));
            for (int i = 0; i < houses.length; i++) {
                int childLeft = Math.round(offsetX + (houses[i][0] - LEVEL_VIEW_WIDTH / 2f) * mapScale);
                int childTop = Math.round(offsetY + (houses[i][1] - 174f) * mapScale);
                getChildAt(i).layout(childLeft, childTop, childLeft + childWidth, childTop + childHeight);
            }
            int chestWidth = Math.max(1, Math.round(CHEST_VIEW_WIDTH * mapScale));
            int chestHeight = Math.max(1, Math.round(CHEST_VIEW_HEIGHT * mapScale));
            int chestLeft = Math.round(offsetX + (chest[0] - CHEST_VIEW_WIDTH / 2f) * mapScale);
            int chestTop = Math.round(offsetY + (chest[1] - 105f) * mapScale);
            getChildAt(houses.length).layout(chestLeft, chestTop, chestLeft + chestWidth, chestTop + chestHeight);
        }

        private void clampMap() {
            float scaledWidth = mapBitmap.getWidth() * mapScale;
            float scaledHeight = mapBitmap.getHeight() * mapScale;
            offsetX = scaledWidth <= getWidth() ? (getWidth() - scaledWidth) / 2f : Math.max(getWidth() - scaledWidth, Math.min(0, offsetX));
            offsetY = scaledHeight <= getHeight() ? (getHeight() - scaledHeight) / 2f : Math.max(getHeight() - scaledHeight, Math.min(0, offsetY));
        }

        void focusLevel(int level, boolean animate) {
            int index = Math.max(0, Math.min(houses.length - 1, level - 1));
            float targetX = getWidth() * .5f - houses[index][0] * mapScale;
            float targetY = getHeight() * .54f - houses[index][1] * mapScale;
            if (!animate) {
                offsetX = targetX; offsetY = targetY; clampMap(); positionLevelViews(); invalidate(); updatePageIndicator();
                return;
            }
            final float startX = offsetX, startY = offsetY;
            final long started = System.currentTimeMillis();
            Runnable step = new Runnable() {
                @Override public void run() {
                    float progress = Math.min(1f, (System.currentTimeMillis() - started) / 320f);
                    float eased = 1f - (1f - progress) * (1f - progress);
                    offsetX = startX + (targetX - startX) * eased;
                    offsetY = startY + (targetY - startY) * eased;
                    clampMap(); positionLevelViews(); invalidate(); updatePageIndicator();
                    if (progress < 1f) postDelayed(this, 16);
                }
            };
            post(step);
        }

        private void updatePageIndicator() {
            if (forestPageDots == null || getWidth() <= 0) return;
            float scrollable = mapBitmap.getWidth() * mapScale - getWidth();
            int page = scrollable <= 0 ? 1 : Math.max(0, Math.min(2, Math.round((-offsetX / scrollable) * 2f)));
            forestPageDots.setText(page == 0 ? "●  •  •" : page == 1 ? "•  ●  •" : "•  •  ●");
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.drawColor(Color.rgb(66, 151, 68));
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
                    clampMap(); positionLevelViews(); invalidate(); updatePageIndicator();
                }
                return true;
            }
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
            setClickable(true); setFocusable(true); setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setContentDescription("1-" + level);
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = getWidth() / 260f;
            canvas.save(); canvas.scale(scale, scale);
            float centerX = 130f;
            boolean unlocked = levelUnlocked(level);
            boolean current = level == currentForestLevel() && unlocked;
            int earned = levelStars(level);

            if (current) {
                float pulse = .5f + .5f * (float) Math.sin(System.currentTimeMillis() / 300f);
                paint.setStyle(Paint.Style.FILL); paint.setColor(Color.argb(Math.round(55 + pulse * 35), 255, 226, 70));
                paint.setShadowLayer(16 + pulse * 10, 0, 0, Color.argb(170, 255, 220, 42));
                canvas.drawCircle(centerX, 108, 68 + pulse * 4, paint); paint.clearShadowLayer();
                postInvalidateDelayed(32);
            }

            drawHouseSprite(canvas, centerX, unlocked && (earned > 0 || current));
            drawLevelStars(canvas, centerX, earned);
            if (!unlocked) drawLock(canvas, centerX, 112);

            String[] titles = {
                tr("三角形的边", "Triangle Sides", "Sisi Segitiga"), tr("认识直角", "Right Angles", "Sudut Siku-siku"),
                tr("勾股定理", "Pythagorean", "Pythagoras"), tr("面积公式", "Area Formula", "Rumus Luas"),
                tr("周长挑战", "Perimeter", "Keliling"), tr("图形综合", "Mixed Shapes", "Bangun Gabungan"),
                tr("章节挑战", "Chapter Test", "Tantangan Bab")
            };
            RectF card = new RectF(54, 166, 206, 226);
            Path tail = new Path(); tail.moveTo(113, card.top + 2); tail.lineTo(130, card.top - 17); tail.lineTo(147, card.top + 2); tail.close();
            paint.setColor(unlocked ? Color.rgb(54, 128, 42) : Color.rgb(99, 108, 99));
            paint.setShadowLayer(9, 0, 5, Color.argb(110, 24, 58, 25));
            canvas.drawPath(tail, paint); canvas.drawRoundRect(card, 20, 20, paint); paint.clearShadowLayer();
            paint.setTextAlign(Paint.Align.CENTER); paint.setColor(Color.WHITE); paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextSize(21);
            canvas.drawText("1-" + level, centerX, 190, paint);
            paint.setTextSize(lang.equals("id") ? 12 : 15); canvas.drawText(titles[level - 1], centerX, 213, paint);

            if (current) {
                RectF currentPill = new RectF(78, 234, 182, 263); paint.setColor(Color.rgb(250, 245, 222)); canvas.drawRoundRect(currentPill, 15, 15, paint);
                paint.setTextSize(12); paint.setColor(Color.rgb(48, 103, 40));
                canvas.drawText(tr("继续学习  ›", "CONTINUE  ›", "LANJUT  ›"), centerX, 253, paint);
            } else if (!unlocked) {
                paint.setTextSize(11); paint.setColor(Color.WHITE);
                canvas.drawText(tr("完成前一关解锁", "FINISH PREVIOUS", "SELESAIKAN DULU"), centerX, 247, paint);
            }
            canvas.restore();
        }

        private void drawHouseSprite(Canvas canvas, float centerX, boolean completed) {
            Bitmap sprite = houseSprite(completed);
            paint.setStyle(Paint.Style.FILL); paint.setFilterBitmap(true);
            paint.setShadowLayer(7, 0, 5, Color.argb(90, 35, 67, 31));
            canvas.drawBitmap(sprite, null, new RectF(centerX - 57, 44, centerX + 57, 174), paint);
            paint.clearShadowLayer();
        }

        private void drawLevelStars(Canvas canvas, float centerX, int earned) {
            Bitmap star = levelStarSprite();
            float size = 25f, gap = 4f, startX = centerX - (size * 3f + gap * 2f) / 2f;
            for (int index = 0; index < 3; index++) {
                boolean collected = index < earned;
                paint.setAlpha(collected ? 255 : 92); paint.setColorFilter(collected ? null : grayStarFilter);
                float left = startX + index * (size + gap);
                canvas.drawBitmap(star, null, new RectF(left, 14, left + size, 39), paint);
            }
            paint.setAlpha(255); paint.setColorFilter(null);
        }

        private void drawLock(Canvas canvas, float x, float y) {
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(7); paint.setStrokeCap(Paint.Cap.ROUND); paint.setColor(Color.WHITE);
            canvas.drawArc(new RectF(x - 18, y - 30, x + 18, y + 7), 190, 160, false, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.rgb(244, 246, 241));
            canvas.drawRoundRect(new RectF(x - 28, y - 5, x + 28, y + 42), 9, 9, paint);
            paint.setColor(Color.rgb(70, 78, 72)); canvas.drawCircle(x, y + 14, 6, paint); canvas.drawRoundRect(new RectF(x - 3, y + 14, x + 3, y + 29), 3, 3, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { pressedDown = true; animate().scaleX(.94f).scaleY(.94f).setDuration(90).start(); return true; }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                if (pressedDown && event.getX() >= 0 && event.getX() <= getWidth() && event.getY() >= 0 && event.getY() <= getHeight()) performClick();
                pressedDown = false; return true;
            }
            if (event.getAction() == MotionEvent.ACTION_CANCEL) { pressedDown = false; animate().scaleX(1f).scaleY(1f).setDuration(130).start(); return true; }
            return true;
        }

        @Override public boolean performClick() { super.performClick(); return true; }
    }

    private class RewardChestView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean pressedDown;

        RewardChestView() {
            super(MainActivity.this);
            setClickable(true); setFocusable(true); setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setContentDescription(tr("第五关奖励宝箱", "Level five reward chest", "Peti hadiah level lima"));
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = getWidth() / 180f; canvas.save(); canvas.scale(scale, scale);
            boolean ready = completedForestLevels() >= 5;
            boolean claimed = prefs.getBoolean("forest_chest_claimed", false);
            paint.setColor(Color.argb(105, 18, 62, 23)); canvas.drawOval(new RectF(38, 125, 142, 151), paint);
            paint.setColor(Color.rgb(137, 139, 128)); canvas.drawOval(new RectF(38, 108, 142, 150), paint);
            paint.setColor(Color.rgb(205, 207, 192)); canvas.drawOval(new RectF(47, 105, 133, 137), paint);
            paint.setShadowLayer(ready && !claimed ? 18 : 6, 0, 3, ready && !claimed ? Color.YELLOW : Color.argb(100, 22, 55, 24));
            paint.setColor(claimed ? Color.rgb(126, 108, 80) : Color.rgb(146, 82, 35)); canvas.drawRoundRect(new RectF(57, 75, 123, 126), 10, 10, paint); paint.clearShadowLayer();
            paint.setColor(claimed ? Color.rgb(175, 157, 122) : Color.rgb(244, 166, 55)); canvas.drawRoundRect(new RectF(57, 70, 123, 98), 11, 11, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(5); paint.setColor(Color.rgb(255, 211, 106)); canvas.drawRoundRect(new RectF(63, 76, 117, 121), 6, 6, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.rgb(255, 224, 139)); canvas.drawRoundRect(new RectF(84, 91, 96, 109), 4, 4, paint);

            RectF bubble = new RectF(14, 5, 166, 59); paint.setColor(Color.argb(238, 255, 255, 242)); paint.setShadowLayer(7, 0, 4, Color.argb(90, 18, 55, 23)); canvas.drawRoundRect(bubble, 18, 18, paint); paint.clearShadowLayer();
            Path tail = new Path(); tail.moveTo(78, 58); tail.lineTo(90, 70); tail.lineTo(102, 58); tail.close(); canvas.drawPath(tail, paint);
            paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(13); paint.setColor(Color.rgb(55, 91, 47));
            String first = claimed ? tr("宝箱已领取", "Chest claimed", "Peti diambil") : ready ? tr("宝箱可以领取！", "Chest is ready!", "Peti siap!") : tr("通过第 5 关", "Pass level 5", "Lewati level 5");
            String second = claimed ? tr("继续探索吧", "Keep exploring", "Terus jelajah") : ready ? tr("点击打开", "Tap to open", "Ketuk buka") : tr("领取宝箱", "to unlock", "untuk membuka");
            canvas.drawText(first, 90, 28, paint); canvas.drawText(second, 90, 47, paint);
            canvas.restore();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { pressedDown = true; animate().scaleX(.94f).scaleY(.94f).setDuration(90).start(); return true; }
            if (event.getAction() == MotionEvent.ACTION_UP) { animate().scaleX(1f).scaleY(1f).setDuration(130).start(); if (pressedDown) performClick(); pressedDown = false; return true; }
            if (event.getAction() == MotionEvent.ACTION_CANCEL) { pressedDown = false; animate().scaleX(1f).scaleY(1f).setDuration(130).start(); return true; }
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
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        root.removeAllViews();
        LinearLayout shell = column(); shell.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        ScrollView scroll = new ScrollView(this); LinearLayout content = column(); pad(content, 18, 18); scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1)); shell.addView(bottomNav(0)); root.addView(shell);

        int selectedGrade = Math.max(1, Math.min(9, prefs.getInt("current_grade", 3)));
        int screenWidthDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        boolean compactHeader = screenWidthDp < 390;
        int monkeySize = compactHeader ? 74 : 84;
        int selectorWidth = compactHeader ? 100 : 112;
        int selectorHeight = compactHeader ? 38 : 40;
        FrameLayout top = new FrameLayout(this);
        GradientDrawable topBackground = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.rgb(211, 247, 250), Color.rgb(231, 249, 226), Color.rgb(255, 252, 222)});
        topBackground.setCornerRadius(dp(26)); top.setBackground(topBackground); top.setElevation(dp(3));
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(-1, -2);
        topParams.setMargins(0, 0, 0, dp(16));
        top.setLayoutParams(topParams);

        LinearLayout topLine = row(); topLine.setGravity(Gravity.CENTER_VERTICAL); pad(topLine, 10, 10);
        ImageView monkey = new ImageView(this); loadAnimatedMonkey(monkey);
        topLine.addView(monkey, new LinearLayout.LayoutParams(dp(monkeySize), dp(monkeySize)));
        LinearLayout greeting = column();
        greeting.setPadding(dp(6), 0, dp(8), 0);
        TextView greetingTitle = text(tr("你好，小知同学！", "Hello, Xiaozhi!", "Halo, Xiaozhi!"), compactHeader ? 16 : 18, INK, true); greetingTitle.setSingleLine(true); greeting.addView(greetingTitle);
        TextView greetingSubtitle = text(tr("今天也要开心学习呀～", "Let's enjoy learning~", "Mari belajar dengan gembira~"), compactHeader ? 10 : 12, Color.rgb(105, 116, 108), false); greetingSubtitle.setSingleLine(true); greeting.addView(greetingSubtitle);
        greeting.addView(space(compactHeader ? 7 : 9));
        TextView streak = text(tr("🔥  连续学习 7 天", "🔥  7-day streak", "🔥  Belajar 7 hari"), compactHeader ? 10 : 12, Color.rgb(224, 93, 40), true);
        streak.setGravity(Gravity.CENTER); streak.setBackground(rounded(Color.argb(232, 255, 244, 239), 20));
        greeting.addView(streak, new LinearLayout.LayoutParams(-1, dp(compactHeader ? 36 : 40)));
        topLine.addView(greeting, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout selectors = column(); selectors.setGravity(Gravity.CENTER);
        Spinner languageSpinner = new Spinner(this); String[] languageOptions = {"中文  ▾", "English  ▾", "Bahasa  ▾"};
        languageSpinner.setBackground(rounded(Color.argb(242, 255, 255, 255), 24));
        languageSpinner.setAdapter(compactSpinnerAdapter(languageOptions, R.drawable.ic_language_small));
        languageSpinner.setSelection(lang.equals("en") ? 1 : lang.equals("id") ? 2 : 0, false);
        languageSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> { String next = position == 1 ? "en" : position == 2 ? "id" : "zh"; if (!next.equals(lang)) { lang = next; prefs.edit().putString("language", lang).apply(); showHome(); } }));
        selectors.addView(languageSpinner, new LinearLayout.LayoutParams(dp(selectorWidth), dp(selectorHeight)));
        selectors.addView(space(compactHeader ? 4 : 5));
        Spinner gradeSpinner = new Spinner(this); gradeSpinner.setBackground(rounded(Color.argb(242, 255, 255, 255), 24));
        String[] grades = new String[9];
        for (int i = 0; i < 9; i++) grades[i] = tr((i + 1) + "年级  ▾", "Grade " + (i + 1) + "  ▾", "Kelas " + (i + 1) + "  ▾");
        gradeSpinner.setAdapter(compactSpinnerAdapter(grades, R.drawable.ic_grade_small));
        gradeSpinner.setSelection(selectedGrade - 1, false);
        gradeSpinner.setOnItemSelectedListener(new SimpleSelectionListener(position -> { int next = position + 1; if (next != prefs.getInt("current_grade", 3)) { prefs.edit().putInt("current_grade", next).apply(); showHome(); } }));
        selectors.addView(gradeSpinner, new LinearLayout.LayoutParams(dp(selectorWidth), dp(selectorHeight)));
        topLine.addView(selectors, new LinearLayout.LayoutParams(dp(selectorWidth), -2));
        top.addView(topLine, new FrameLayout.LayoutParams(-1, -2));

        TextView sparkle = text("✦", compactHeader ? 16 : 19, Color.rgb(255, 201, 39), true);
        FrameLayout.LayoutParams sparkleParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT); sparkleParams.setMargins(dp(5), dp(4), 0, 0); top.addView(sparkle, sparkleParams);
        TextView sparkleTwo = text("✦", compactHeader ? 14 : 17, Color.rgb(255, 201, 39), true);
        FrameLayout.LayoutParams sparkleTwoParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.RIGHT); sparkleTwoParams.setMargins(0, 0, dp(selectorWidth + 8), dp(10)); top.addView(sparkleTwo, sparkleTwoParams);
        content.addView(top);

        LinearLayout progress = card(); progress.setBackground(gradient(Color.rgb(255, 247, 216), Color.rgb(255, 253, 239), 24)); pad(progress, 20, 19);
        progress.addView(text(tr("🌟  今日学习进度", "🌟  Today's learning progress", "🌟  Progres belajar hari ini"), 15, Color.rgb(175, 113, 16), true));
        progress.addView(space(10));
        LinearLayout progressBody = row(); progressBody.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout progressCopy = column();
        progressCopy.addView(text(tr("数学学习到第 3 单元", "Math learning · Unit 3", "Matematika · Unit 3"), 24, INK, true));
        progressCopy.addView(space(15));
        LinearLayout progressBar = row(); progressBar.setBackground(rounded(Color.rgb(255, 238, 188), 7));
        View progressDone = new View(this); progressDone.setBackground(rounded(Color.rgb(255, 187, 43), 7));
        progressBar.addView(progressDone, new LinearLayout.LayoutParams(0, dp(11), 72));
        progressBar.addView(new Space(this), new LinearLayout.LayoutParams(0, dp(11), 28));
        progressCopy.addView(progressBar, new LinearLayout.LayoutParams(-1, dp(11)));
        progressCopy.addView(space(17));
        TextView continueLink = text(tr("继续学习   →", "Continue learning   →", "Lanjut belajar   →"), 16, Color.WHITE, true);
        continueLink.setGravity(Gravity.CENTER); continueLink.setBackground(gradient(Color.rgb(76, 174, 87), Color.rgb(63, 159, 74), 22));
        continueLink.setOnClickListener(view -> showLesson()); progressCopy.addView(continueLink, new LinearLayout.LayoutParams(-1, dp(52)));
        progressBody.addView(progressCopy, new LinearLayout.LayoutParams(0, -2, 1));
        LearningProgressRing ring = new LearningProgressRing();
        LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(dp(112), dp(112)); ringParams.setMargins(dp(14), 0, 0, 0);
        progressBody.addView(ring, ringParams); progress.addView(progressBody); content.addView(progress);

        content.addView(space(8));
        LinearLayout courseHeading = row();
        LinearLayout courseHeadingCopy = column();
        courseHeadingCopy.addView(text(tr("🎯  今日课程", "🎯  Today's courses", "🎯  Pelajaran hari ini"), 22, INK, true));
        courseHeadingCopy.addView(text(tr("布迪为你准备好啦", "Budi has everything ready", "Budi sudah menyiapkan semuanya"), 13, MUTED, false));
        courseHeading.addView(courseHeadingCopy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView viewAll = text(tr("查看全部  ›", "View all  ›", "Lihat semua  ›"), 13, PURPLE, true); viewAll.setGravity(Gravity.CENTER_VERTICAL); courseHeading.addView(viewAll);
        content.addView(courseHeading); content.addView(space(13));
        String[] primarySubjects = {tr("语文", "Chinese", "Bahasa Mandarin"), tr("数学", "Mathematics", "Matematika"), tr("英语", "English", "Bahasa Inggris")};
        String[] juniorSubjects = {tr("语文", "Chinese", "Bahasa Mandarin"), tr("数学", "Mathematics", "Matematika"), tr("英语", "English", "Bahasa Inggris"), tr("物理", "Physics", "Fisika"), tr("化学", "Chemistry", "Kimia"), tr("生物", "Biology", "Biologi"), tr("历史", "History", "Sejarah")};
        String[] primaryDescriptions = {tr("提升阅读与表达能力", "Build reading and expression skills", "Tingkatkan kemampuan membaca"), tr("掌握思维与计算技巧", "Master thinking and calculation", "Kuasai logika dan perhitungan"), tr("培养语言与应用能力", "Build practical language skills", "Kembangkan kemampuan bahasa")};
        String[] juniorDescriptions = {tr("提升阅读与表达能力", "Build reading and expression skills", "Tingkatkan kemampuan membaca"), tr("掌握思维与计算技巧", "Master thinking and calculation", "Kuasai logika dan perhitungan"), tr("培养语言与应用能力", "Build practical language skills", "Kembangkan kemampuan bahasa"), tr("探索力与运动规律", "Explore force and motion", "Jelajahi gaya dan gerak"), tr("发现物质变化奥秘", "Discover how matter changes", "Temukan perubahan materi"), tr("认识生命与自然", "Understand life and nature", "Pahami kehidupan dan alam"), tr("穿越时间认识世界", "Explore the world through time", "Jelajahi dunia melalui waktu")};
        String[] subjects = selectedGrade <= 6 ? primarySubjects : juniorSubjects;
        String[] descriptions = selectedGrade <= 6 ? primaryDescriptions : juniorDescriptions;
        String[] subjectIcons = {"📖", "1 2\n3 4", "abc", "⚡", "⚗", "🌱", "⌛"};
        int[] colors = {Color.rgb(255, 235, 215), Color.rgb(225, 246, 218), Color.rgb(216, 242, 252), Color.rgb(234, 228, 252), Color.rgb(255, 244, 195), Color.rgb(218, 245, 235), Color.rgb(255, 224, 224)};
        int[] accentColors = {Color.rgb(255, 139, 112), Color.rgb(73, 199, 123), Color.rgb(69, 166, 239), Color.rgb(132, 104, 220), Color.rgb(229, 174, 49), Color.rgb(65, 170, 126), Color.rgb(212, 101, 136)};
        LinearLayout courseList = column(); pad(courseList, 2, 4);
        for (int i = 0; i < subjects.length; i++) {
            LinearLayout subjectCard = row(); subjectCard.setGravity(Gravity.CENTER_VERTICAL); subjectCard.setBackground(gradient(colors[i], Color.argb(245, 255, 255, 255), 20)); pad(subjectCard, 16, 12);
            TextView subjectIcon = text(subjectIcons[i], i == 1 ? 15 : 22, Color.WHITE, true); subjectIcon.setGravity(Gravity.CENTER); subjectIcon.setLineSpacing(0, .85f); subjectIcon.setBackground(rounded(accentColors[i], 14));
            subjectCard.addView(subjectIcon, new LinearLayout.LayoutParams(dp(52), dp(52)));
            Space subjectGap = new Space(this); subjectCard.addView(subjectGap, new LinearLayout.LayoutParams(dp(12), 1));
            LinearLayout subjectCopy = column(); subjectCopy.addView(text(subjects[i], 18, INK, true));
            TextView description = text(descriptions[i], 12, MUTED, false); description.setMaxLines(1); subjectCopy.addView(description);
            subjectCard.addView(subjectCopy, new LinearLayout.LayoutParams(0, -2, 1));
            int lessons = i == 1 ? 2 : 1;
            TextView lessonCount = text(lessons + tr("课时", " lesson" + (lessons > 1 ? "s" : ""), " pelajaran"), 13, accentColors[i], true); lessonCount.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL); lessonCount.setPadding(dp(5), 0, dp(8), 0); subjectCard.addView(lessonCount);
            TextView arrow = text("›", 28, accentColors[i], true); arrow.setGravity(Gravity.CENTER); arrow.setBackground(rounded(Color.argb(220, 255, 255, 255), 20)); subjectCard.addView(arrow, new LinearLayout.LayoutParams(dp(40), dp(40)));
            final boolean math = i == 1; subjectCard.setOnClickListener(view -> { if (math) showGameMap(); else toast(tr("课程即将上线", "Course coming soon", "Pelajaran segera hadir")); });
            subjectCard.setElevation(dp(1));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, dp(86)); cardParams.setMargins(0, 0, 0, dp(10)); courseList.addView(subjectCard, cardParams);
        }
        content.addView(courseList, new LinearLayout.LayoutParams(-1, -2));
        content.addView(space(18));
    }

    private void showGameMap() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        root.removeAllViews();
        FrameLayout mapScreen = new FrameLayout(this); mapScreen.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        activeForestMap = new InteractiveGameMap(); mapScreen.addView(activeForestMap, new FrameLayout.LayoutParams(-1, -1));
        int screenWidthDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        boolean compactHud = screenWidthDp < 500;

        LinearLayout topBar = row(); topBar.setGravity(Gravity.CENTER_VERTICAL); pad(topBar, 8, 6);
        TextView back = text("‹", 38, Color.rgb(48, 90, 48), true); back.setGravity(Gravity.CENTER);
        back.setBackground(rounded(Color.argb(244, 249, 255, 237), 22)); back.setElevation(dp(4)); back.setOnClickListener(view -> showHome());
        topBar.addView(back, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout chapter = row(); chapter.setGravity(Gravity.CENTER_VERTICAL); chapter.setBackground(rounded(Color.argb(205, 13, 91, 126), 22)); pad(chapter, 10, 5);
        TextView tree = text("🌲", 26, Color.WHITE, false); tree.setGravity(Gravity.CENTER); tree.setBackground(rounded(Color.argb(100, 255, 255, 255), 18));
        chapter.addView(tree, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout chapterCopy = column(); chapterCopy.setPadding(dp(9), 0, 0, 0);
        TextView chapterTitle = text(tr("数学森林", "Math Forest", "Hutan Matematika"), 18, Color.WHITE, true); chapterTitle.setSingleLine(true); chapterCopy.addView(chapterTitle);
        forestProgressText = text("", 11, Color.WHITE, true); forestProgressText.setSingleLine(true); chapterCopy.addView(forestProgressText);
        chapter.addView(chapterCopy, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams chapterParams = new LinearLayout.LayoutParams(0, dp(58), 1); chapterParams.setMargins(dp(8), 0, compactHud ? 0 : dp(7), 0); topBar.addView(chapter, chapterParams);

        forestStarCounter = forestHudPill("★ " + forestStars() + "  +", Color.rgb(255, 211, 51), view -> showStarGuide());
        forestHeartCounter = forestHudPill("♥ " + forestHearts() + "  +", Color.rgb(255, 82, 82), view -> showHeartStore());
        if (compactHud) {
            LinearLayout resources = row(); resources.setGravity(Gravity.CENTER_VERTICAL);
            resources.addView(forestStarCounter, new LinearLayout.LayoutParams(dp(88), dp(46)));
            LinearLayout.LayoutParams compactHearts = new LinearLayout.LayoutParams(dp(78), dp(46)); compactHearts.setMargins(dp(6), 0, 0, 0); resources.addView(forestHeartCounter, compactHearts);
            FrameLayout.LayoutParams resourcesParams = new FrameLayout.LayoutParams(dp(172), dp(48), Gravity.TOP | Gravity.RIGHT); resourcesParams.setMargins(0, dp(78), dp(9), 0); mapScreen.addView(resources, resourcesParams);
        } else {
            topBar.addView(forestStarCounter, new LinearLayout.LayoutParams(dp(88), dp(48)));
            LinearLayout.LayoutParams heartsParams = new LinearLayout.LayoutParams(dp(78), dp(48)); heartsParams.setMargins(dp(6), 0, 0, 0); topBar.addView(forestHeartCounter, heartsParams);
        }
        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(-1, dp(72), Gravity.TOP); topParams.setMargins(dp(7), dp(6), dp(7), 0); mapScreen.addView(topBar, topParams);

        TextView chapterReward = text("🎁  " + tr("章节奖励", "Chapter reward", "Hadiah bab"), 14, Color.rgb(55, 91, 47), true);
        chapterReward.setGravity(Gravity.CENTER); chapterReward.setBackground(rounded(Color.argb(242, 250, 255, 239), 22)); chapterReward.setElevation(dp(4)); chapterReward.setOnClickListener(view -> showChapterReward());
        FrameLayout.LayoutParams rewardParams = new FrameLayout.LayoutParams(dp(132), dp(48), Gravity.TOP | Gravity.RIGHT); rewardParams.setMargins(0, dp(compactHud ? 132 : 82), dp(10), 0); mapScreen.addView(chapterReward, rewardParams);

        LinearLayout dragHint = row(); dragHint.setGravity(Gravity.CENTER); dragHint.setBackground(rounded(Color.argb(239, 255, 255, 247), 22)); dragHint.setElevation(dp(4)); pad(dragHint, 13, 5);
        TextView hand = text("☝", 22, Color.rgb(202, 155, 43), false); dragHint.addView(hand);
        LinearLayout hintCopy = column(); hintCopy.setGravity(Gravity.CENTER); hintCopy.setPadding(dp(8), 0, 0, 0);
        TextView hintLabel = text(tr("左右滑动探索地图", "Swipe to explore the map", "Geser untuk jelajah peta"), 12, Color.rgb(70, 76, 66), true); hintLabel.setGravity(Gravity.CENTER); hintCopy.addView(hintLabel);
        forestPageDots = text("•  ●  •", 14, Color.rgb(83, 148, 65), true); forestPageDots.setGravity(Gravity.CENTER); hintCopy.addView(forestPageDots);
        dragHint.addView(hintCopy);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(-2, dp(58), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); hintParams.setMargins(0, 0, 0, dp(14)); mapScreen.addView(dragHint, hintParams);

        TextView mapButton = text("🗺\n" + tr("地图", "Map", "Peta"), 13, Color.rgb(55, 91, 47), true); mapButton.setGravity(Gravity.CENTER); mapButton.setLineSpacing(0, .95f);
        mapButton.setBackground(rounded(Color.argb(244, 250, 255, 239), 24)); mapButton.setElevation(dp(5)); mapButton.setOnClickListener(view -> showForestMiniMap());
        FrameLayout.LayoutParams mapButtonParams = new FrameLayout.LayoutParams(dp(70), dp(78), Gravity.BOTTOM | Gravity.RIGHT); mapButtonParams.setMargins(0, 0, dp(12), dp(12)); mapScreen.addView(mapButton, mapButtonParams);
        root.addView(mapScreen);
        refreshForestHud();
    }

    private TextView forestHudPill(String value, int accent, View.OnClickListener action) {
        TextView pill = text(value, 17, Color.WHITE, true); pill.setGravity(Gravity.CENTER); pill.setSingleLine(true);
        pill.setShadowLayer(3, 0, 2, Color.argb(160, 30, 55, 24)); pill.setBackground(rounded(Color.argb(205, 48, 72, 37), 22));
        pill.setCompoundDrawablePadding(dp(3)); pill.setOnClickListener(action); pill.setElevation(dp(3));
        return pill;
    }

    private void showLevelMission(int level) {
        int earned = levelStars(level);
        boolean unlocked = levelUnlocked(level);
        String[] titles = {
            tr("三角形的边", "Triangle Sides", "Sisi Segitiga"), tr("认识直角", "Right Angles", "Sudut Siku-siku"),
            tr("勾股定理", "Pythagorean Theorem", "Teorema Pythagoras"), tr("面积公式", "Area Formula", "Rumus Luas"),
            tr("周长挑战", "Perimeter", "Keliling"), tr("图形综合", "Mixed Shapes", "Bangun Gabungan"), tr("章节挑战", "Chapter Challenge", "Tantangan Bab")
        };
        ForestSheetDialog dialog = openForestSheet("1-" + level + "  " + titles[level - 1], unlocked ? tr("三星关卡任务", "Three-star mission", "Misi tiga bintang") : tr("关卡尚未解锁", "Level locked", "Level terkunci"));
        LinearLayout sheet = dialog.sheet;
        if (!unlocked) {
            LinearLayout locked = forestInfoRow("🔒", tr("完成前一关的 3 颗星", "Collect 3 stars in the previous level", "Kumpulkan 3 bintang di level sebelumnya"), tr("解锁后即可挑战本关", "This level opens automatically", "Level akan terbuka otomatis"));
            sheet.addView(locked);
            sheet.addView(space(14));
            Button locate = button(tr("去看前一关", "Go to previous level", "Ke level sebelumnya"), view -> {
                root.removeView(dialog.overlay); if (activeForestMap != null) activeForestMap.focusLevel(level - 1, true);
            });
            sheet.addView(locate, new LinearLayout.LayoutParams(-1, dp(54)));
            return;
        }

        String[] tasks = level == 3 ? new String[]{
            tr("看完本关教学视频", "Finish the lesson video", "Selesaikan video pelajaran"),
            tr("向 AI 学习伙伴提问一次", "Ask your AI partner once", "Tanya partner AI satu kali"),
            tr("答对所有随堂练习", "Get every practice question right", "Jawab semua latihan dengan benar")
        } : new String[]{
            tr("阅读本关知识卡", "Read the knowledge card", "Baca kartu pengetahuan"),
            tr("完成互动问题", "Complete the challenge", "Selesaikan tantangan"),
            tr("一次正确通关", "Answer correctly", "Jawab dengan benar")
        };
        for (int i = 0; i < 3; i++) {
            boolean done = level == 3 ? level13MissionDone(i) : earned == 3; LinearLayout task = row(); task.setBackground(rounded(done ? Color.rgb(229, 248, 222) : Color.rgb(246, 247, 244), 15)); pad(task, 12, 10);
            TextView star = text(done ? "★" : "☆", 22, done ? Color.rgb(255, 181, 25) : MUTED, true); task.addView(star, new LinearLayout.LayoutParams(dp(36), -2)); task.addView(text(tasks[i], 14, done ? INK : MUTED, done), new LinearLayout.LayoutParams(0, -2, 1));
            sheet.addView(task, new LinearLayout.LayoutParams(-1, dp(52))); sheet.addView(space(7));
        }
        sheet.addView(space(6));
        String action = earned == 3 ? tr("再挑战一次", "Replay challenge", "Ulangi tantangan") : tr("开始挑战  →", "Start challenge  →", "Mulai tantangan  →");
        Button enter = button(level == 3 ? tr("进入 1-3 勾股定理  →", "Enter lesson 1-3  →", "Masuk pelajaran 1-3  →") : action, view -> {
            root.removeView(dialog.overlay);
            if (level == 3) showLesson(); else showQuickChallenge(level);
        });
        enter.setTextSize(16); sheet.addView(enter, new LinearLayout.LayoutParams(-1, dp(56)));
    }

    private class ForestSheetDialog {
        final FrameLayout overlay;
        final LinearLayout sheet;
        ForestSheetDialog(FrameLayout overlay, LinearLayout sheet) { this.overlay = overlay; this.sheet = sheet; }
    }

    private ForestSheetDialog openForestSheet(String title, String subtitle) {
        FrameLayout overlay = new FrameLayout(this); overlay.setBackgroundColor(Color.argb(115, 12, 34, 16)); overlay.setOnClickListener(view -> root.removeView(overlay));
        LinearLayout sheet = column(); sheet.setBackground(rounded(Color.rgb(253, 255, 248), 26)); sheet.setElevation(dp(16)); pad(sheet, 20, 18); sheet.setOnClickListener(view -> {});
        LinearLayout heading = row(); heading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout copy = column(); copy.addView(text(title, 22, INK, true)); copy.addView(text(subtitle, 13, PURPLE, true)); heading.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("×", 27, MUTED, false); close.setGravity(Gravity.CENTER); close.setOnClickListener(view -> root.removeView(overlay)); heading.addView(close, new LinearLayout.LayoutParams(dp(44), dp(44)));
        sheet.addView(heading); sheet.addView(space(12));
        FrameLayout.LayoutParams sheetParams = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sheetParams.setMargins(dp(12), 0, dp(12), dp(12)); overlay.addView(sheet, sheetParams);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        return new ForestSheetDialog(overlay, sheet);
    }

    private LinearLayout forestInfoRow(String icon, String title, String detail) {
        LinearLayout item = row(); item.setGravity(Gravity.CENTER_VERTICAL); item.setBackground(rounded(Color.rgb(238, 247, 229), 17)); pad(item, 12, 10);
        TextView symbol = text(icon, 25, INK, false); symbol.setGravity(Gravity.CENTER); item.addView(symbol, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout copy = column(); copy.setPadding(dp(9), 0, 0, 0); copy.addView(text(title, 15, INK, true)); copy.addView(text(detail, 12, MUTED, false)); item.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        return item;
    }

    private String[] quickLevelQuestion(int level) {
        if (level == 1) return new String[]{tr("下列哪组长度能组成三角形？", "Which lengths can form a triangle?", "Panjang mana dapat membentuk segitiga?"), "2, 3, 6", "3, 4, 5", "1, 2, 4", "2, 2, 5", "2"};
        if (level == 2) return new String[]{tr("一个直角是多少度？", "How many degrees are in a right angle?", "Berapa derajat sudut siku-siku?"), "45°", "60°", "90°", "120°", "3"};
        if (level == 4) return new String[]{tr("三角形的面积公式是什么？", "What is the area formula for a triangle?", "Apa rumus luas segitiga?"), tr("底 × 高", "base × height", "alas × tinggi"), tr("底 × 高 ÷ 2", "base × height ÷ 2", "alas × tinggi ÷ 2"), tr("底 + 高", "base + height", "alas + tinggi"), tr("底 × 2", "base × 2", "alas × 2"), "2"};
        if (level == 5) return new String[]{tr("边长为 3、4、5 的三角形，周长是多少？", "A triangle has sides 3, 4 and 5. What is its perimeter?", "Segitiga bersisi 3, 4, 5. Berapa kelilingnya?"), "10", "11", "12", "13", "3"};
        if (level == 6) return new String[]{tr("直角三角形的两条直角边是 6 和 8，斜边是？", "A right triangle has legs 6 and 8. Its hypotenuse is?", "Sisi siku-siku 6 dan 8. Sisi miringnya?"), "9", "10", "11", "12", "2"};
        return new String[]{tr("章节挑战：3² + 4² 等于多少？", "Chapter challenge: what is 3² + 4²?", "Tantangan bab: berapa 3² + 4²?"), "7", "12", "25", "49", "3"};
    }

    private void showQuickChallenge(int level) {
        if (forestHearts() <= 0) { showHeartStore(); return; }
        String[] challenge = quickLevelQuestion(level);
        ForestSheetDialog dialog = openForestSheet("1-" + level + "  " + tr("互动挑战", "Interactive challenge", "Tantangan interaktif"), tr("答对获得 3 颗关卡星", "Answer correctly to earn 3 stars", "Jawab benar untuk 3 bintang"));
        TextView question = text(challenge[0], 19, INK, true); question.setGravity(Gravity.CENTER); question.setBackground(rounded(Color.rgb(239, 248, 230), 18)); pad(question, 14, 15); dialog.sheet.addView(question);
        dialog.sheet.addView(space(12));
        for (int index = 1; index <= 4; index++) {
            final int selected = index;
            Button option = button((char) ('A' + index - 1) + "   " + challenge[index], view -> {
                int correct = Integer.parseInt(challenge[5]);
                if (selected != correct) {
                    spendForestHeart();
                    view.animate().translationX(dp(7)).setDuration(60).withEndAction(() -> view.animate().translationX(0).setDuration(80).start()).start();
                    toast(tr("再想一想，体力 -1", "Try again. One heart used.", "Coba lagi. Satu hati terpakai."));
                    if (forestHearts() <= 0) { root.removeView(dialog.overlay); showHeartStore(); }
                    return;
                }
                boolean firstClear = levelStars(level) < 3;
                SharedPreferences.Editor editor = prefs.edit().putInt("level_1_" + level + "_stars", 3);
                if (firstClear) editor.putInt("forest_currency", forestStars() + 3);
                editor.apply();
                root.removeView(dialog.overlay); refreshForestHud();
                toast(firstClear ? tr("三星通关！星星 +3", "Three-star clear! +3 stars", "Lulus tiga bintang! +3") : tr("复习完成！", "Review complete!", "Ulasan selesai!"));
                int next = Math.min(7, level + 1); if (activeForestMap != null) activeForestMap.focusLevel(next, true);
            });
            option.setTextColor(INK); option.setBackground(rounded(Color.WHITE, 16)); option.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(54)); params.setMargins(0, 0, 0, dp(8)); dialog.sheet.addView(option, params);
        }
    }

    private void showStarGuide() {
        ForestSheetDialog dialog = openForestSheet(tr("星星中心", "Star center", "Pusat bintang"), tr("学习和挑战都能获得星星", "Earn stars by learning and playing", "Dapatkan bintang dari belajar"));
        dialog.sheet.addView(forestInfoRow("★", tr("完成关卡任务", "Complete level missions", "Selesaikan misi level"), tr("每个任务 +1 星", "+1 star per mission", "+1 bintang per misi")));
        dialog.sheet.addView(space(8)); dialog.sheet.addView(forestInfoRow("🎯", tr("三星通关", "Clear a quick challenge", "Selesaikan tantangan"), tr("首次通关 +3 星", "+3 stars on first clear", "+3 bintang pertama")));
        dialog.sheet.addView(space(8)); dialog.sheet.addView(forestInfoRow("🎁", tr("领取森林奖励", "Claim forest rewards", "Ambil hadiah hutan"), tr("宝箱和章节奖励可领取", "Chest and chapter bonuses", "Bonus peti dan bab")));
    }

    private void showHeartStore() {
        ForestSheetDialog dialog = openForestSheet(tr("体力补给站", "Heart station", "Stasiun hati"), tr("答错挑战题会消耗 1 点体力", "A wrong answer costs one heart", "Jawaban salah memakai satu hati"));
        dialog.sheet.addView(forestInfoRow("♥", tr("当前体力：", "Current hearts: ", "Hati saat ini: ") + forestHearts() + "/" + MAX_FOREST_HEARTS, tr("星星余额：", "Star balance: ", "Saldo bintang: ") + forestStars()));
        dialog.sheet.addView(space(14));
        if (forestHearts() >= MAX_FOREST_HEARTS) {
            TextView full = text(tr("体力已满，继续探索吧！", "Hearts are full. Keep exploring!", "Hati penuh. Lanjut menjelajah!"), 15, PURPLE, true); full.setGravity(Gravity.CENTER); dialog.sheet.addView(full);
            return;
        }
        Button refill = button(tr("使用 20 星补充 1 点体力", "Spend 20 stars for 1 heart", "Gunakan 20 bintang untuk 1 hati"), view -> {
            if (forestStars() < 20) { toast(tr("星星不足", "Not enough stars", "Bintang tidak cukup")); return; }
            prefs.edit().putInt("forest_currency", forestStars() - 20).putInt("forest_hearts", Math.min(MAX_FOREST_HEARTS, forestHearts() + 1)).apply();
            root.removeView(dialog.overlay); refreshForestHud(); toast(tr("体力 +1", "Heart +1", "Hati +1"));
        });
        dialog.sheet.addView(refill, new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private void showTreasureReward() {
        boolean ready = completedForestLevels() >= 5;
        boolean claimed = prefs.getBoolean("forest_chest_claimed", false);
        ForestSheetDialog dialog = openForestSheet(tr("森林宝箱", "Forest chest", "Peti hutan"), claimed ? tr("奖励已领取", "Reward already claimed", "Hadiah sudah diambil") : ready ? tr("第 5 关奖励已解锁", "Level 5 reward unlocked", "Hadiah level 5 terbuka") : tr("通过第 5 关解锁", "Clear level 5 to unlock", "Lewati level 5 untuk membuka"));
        dialog.sheet.addView(forestInfoRow("🎁", tr("宝箱奖励", "Chest reward", "Hadiah peti"), tr("25 星星 + 体力全满", "25 stars + full hearts", "25 bintang + hati penuh")));
        dialog.sheet.addView(space(14));
        if (!ready || claimed) return;
        Button claim = button(tr("打开宝箱", "Open chest", "Buka peti"), view -> {
            prefs.edit().putBoolean("forest_chest_claimed", true).putInt("forest_currency", forestStars() + 25).putInt("forest_hearts", MAX_FOREST_HEARTS).apply();
            root.removeView(dialog.overlay); refreshForestHud(); toast(tr("宝箱已打开：星星 +25，体力已补满", "Chest opened: +25 stars and full hearts", "Peti dibuka: +25 bintang dan hati penuh"));
        });
        dialog.sheet.addView(claim, new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private void showChapterReward() {
        boolean ready = completedForestLevels() == 7;
        boolean claimed = prefs.getBoolean("forest_chapter_reward_claimed", false);
        ForestSheetDialog dialog = openForestSheet(tr("第 1 章奖励", "Chapter 1 reward", "Hadiah Bab 1"), chapterEarnedStars() + "/21 ★  ·  " + chapterCompletionPercent() + "%");
        dialog.sheet.addView(forestInfoRow("🏆", tr("点亮全部 21 颗关卡星", "Light all 21 level stars", "Nyalakan semua 21 bintang"), tr("奖励：50 星星 + 章节勋章", "Reward: 50 stars + chapter badge", "Hadiah: 50 bintang + lencana")));
        dialog.sheet.addView(space(12));
        LinearLayout progress = row(); progress.setBackground(rounded(Color.rgb(226, 235, 216), 7));
        View done = new View(this); done.setBackground(rounded(Color.rgb(91, 169, 88), 7)); progress.addView(done, new LinearLayout.LayoutParams(0, dp(12), Math.max(1, chapterEarnedStars()))); progress.addView(new Space(this), new LinearLayout.LayoutParams(0, dp(12), Math.max(1, 21 - chapterEarnedStars()))); dialog.sheet.addView(progress, new LinearLayout.LayoutParams(-1, dp(12)));
        dialog.sheet.addView(space(14));
        if (!ready || claimed) {
            TextView status = text(claimed ? tr("章节奖励已领取", "Chapter reward claimed", "Hadiah bab diambil") : tr("继续完成后续关卡即可领取", "Complete the remaining levels to claim", "Selesaikan level tersisa"), 14, MUTED, true); status.setGravity(Gravity.CENTER); dialog.sheet.addView(status); return;
        }
        Button claim = button(tr("领取章节奖励", "Claim chapter reward", "Ambil hadiah bab"), view -> {
            prefs.edit().putBoolean("forest_chapter_reward_claimed", true).putInt("forest_currency", forestStars() + 50).apply(); root.removeView(dialog.overlay); refreshForestHud(); toast(tr("章节奖励已领取，星星 +50", "Chapter reward claimed: +50 stars", "Hadiah bab: +50 bintang"));
        }); dialog.sheet.addView(claim, new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private void showForestMiniMap() {
        ForestSheetDialog dialog = openForestSheet(tr("数学森林地图", "Math Forest map", "Peta Hutan Matematika"), tr("选择关卡快速定位", "Choose a level to jump there", "Pilih level untuk berpindah"));
        GridLayout grid = new GridLayout(this); grid.setColumnCount(4); grid.setUseDefaultMargins(true);
        for (int level = 1; level <= 7; level++) {
            final int selected = level; boolean unlocked = levelUnlocked(level); int stars = levelStars(level);
            TextView node = text((unlocked ? "" : "🔒 ") + "1-" + level + "\n" + (stars == 3 ? "★★★" : stars + "/3 ★"), 13, unlocked ? INK : MUTED, true);
            node.setGravity(Gravity.CENTER); node.setBackground(rounded(unlocked ? Color.rgb(228, 247, 218) : Color.rgb(237, 239, 234), 16));
            node.setOnClickListener(view -> { root.removeView(dialog.overlay); if (activeForestMap != null) activeForestMap.focusLevel(selected, true); });
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(); params.width = 0; params.height = dp(70); params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); grid.addView(node, params);
        }
        dialog.sheet.addView(grid, new LinearLayout.LayoutParams(-1, -2));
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
            boolean newlyEarned = completeLevel13Mission("level_1_3_video");
            refreshLessonMission.run();
            toast(newlyEarned ? tr("视频看完啦，星星 +1！", "Video complete—star +1!", "Video selesai—bintang +1!") : tr("视频复习完成", "Video review complete", "Ulasan video selesai"));
        });

        LinearLayout tutor = card();
        tutor.setBackground(rounded(Color.rgb(222, 244, 251), 22));
        LinearLayout tutorHeading = row();
        ImageView tutorMonkey = new ImageView(this); loadAnimatedMonkey(tutorMonkey);
        tutorHeading.addView(tutorMonkey, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout tutorCopy = column(); tutorCopy.setPadding(dp(10), 0, 0, 0);
        tutorCopy.addView(text(tr("布迪 AI 学习伙伴", "Budi AI Study Buddy", "Budi, Teman Belajar AI"), 18, INK, true));
        tutorCopy.addView(text(tr("哪里没听懂？现在就问我", "What is unclear? Ask me now", "Ada yang belum jelas? Tanya aku"), 13, MUTED, false));
        tutorHeading.addView(tutorCopy, new LinearLayout.LayoutParams(0, -2, 1)); tutor.addView(tutorHeading); tutor.addView(space(10));
        EditText input = new EditText(this); input.setHint(tr("例如：为什么要平方？", "For example: Why do we square?", "Contoh: Mengapa harus dikuadratkan?"));
        input.setSingleLine(false); input.setTextColor(INK); input.setHintTextColor(MUTED); input.setBackground(rounded(Color.WHITE, 15)); pad(input, 13, 9);
        tutor.addView(input, new LinearLayout.LayoutParams(-1, dp(58))); tutor.addView(space(9));
        TextView tutorReply = text(tr("记住：勾股定理只适用于直角三角形。a² + b² = c²，其中 c 是斜边。", "Remember: the theorem applies only to right triangles. a² + b² = c², where c is the hypotenuse.", "Ingat: teorema ini hanya berlaku pada segitiga siku-siku. a² + b² = c², dan c adalah sisi miring."), 13, INK, false);
        tutorReply.setBackground(rounded(Color.WHITE, 14)); pad(tutorReply, 12, 10); tutorReply.setVisibility(View.GONE);
        String askLabel = tr("问问布迪", "Ask Budi", "Tanya Budi");
        Button askButton = button(askLabel, null);
        askButton.setOnClickListener(view -> {
            String question = input.getText().toString().trim();
            if (question.isEmpty()) {
                toast(tr("先写下你的问题吧", "Type a question first", "Tulis pertanyaanmu dulu"));
                return;
            }
            if (!DeepSeekClient.isConfigured()) {
                toast(tr("尚未配置 DeepSeek 密钥", "DeepSeek key is not configured", "Kunci DeepSeek belum dikonfigurasi"));
                return;
            }

            askButton.setEnabled(false); input.setEnabled(false);
            askButton.setText(tr("布迪正在思考…", "Budi is thinking…", "Budi sedang berpikir…"));
            tutorReply.setText(tr("正在结合视频内容回答…", "Answering with the video context…", "Menjawab berdasarkan konteks video…"));
            tutorReply.setVisibility(View.VISIBLE);
            DeepSeekClient.ask(question, lang, video.getCurrentPosition(), new DeepSeekClient.Callback() {
                @Override public void onSuccess(String answer) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        LearningHistoryStore.add(prefs, "video", question, answer);
                        tutorReply.setText(answer);
                        askButton.setEnabled(true); input.setEnabled(true); askButton.setText(askLabel);
                        boolean newlyEarned = completeLevel13Mission("level_1_3_ai");
                        refreshLessonMission.run();
                        toast(newlyEarned ? tr("回答完成，星星 +1！", "Answered—star +1!", "Terjawab—bintang +1!") : tr("提问任务已完成", "Question mission already complete", "Misi bertanya sudah selesai"));
                    });
                }

                @Override public void onError(String message) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        tutorReply.setText(tr("暂时无法回答，请检查网络或稍后重试。", "Unable to answer right now. Check the network and try again.", "Belum dapat menjawab. Periksa jaringan lalu coba lagi.") + "\n" + message);
                        askButton.setEnabled(true); input.setEnabled(true); askButton.setText(askLabel);
                    });
                }
            });
        });
        tutor.addView(askButton, new LinearLayout.LayoutParams(-1, dp(52)));
        tutor.addView(space(9)); tutor.addView(tutorReply);
        content.addView(tutor);

        Button quizButton = button(tr("去完成随堂练习  →", "Start practice  →", "Mulai latihan  →"), view -> startQuiz());
        quizButton.setTextSize(16); content.addView(quizButton, new LinearLayout.LayoutParams(-1, dp(58)));
        content.addView(space(18));
    }

    private void startQuiz(){if(forestHearts()<=0){showHeartStore();return;}quizIndex=0;quizScore=0;showQuestion();}
    private void showQuestion(){
        LinearLayout content=page(tr("课后测验","Lesson Quiz","Kuis Pelajaran"),true); String[] q=question(quizIndex);
        content.addView(text(tr("第 ","Question ","Soal ")+(quizIndex+1)+" / 3",14,PURPLE,true)); content.addView(space(10)); content.addView(text(q[0],20,INK,true)); content.addView(space(16));
        for(int i=1;i<=4;i++){final int answer=i;Button option=button((char)('A'+i-1)+"  "+q[i],v->answer(answer,Integer.parseInt(q[5]),q[0]));option.setTextColor(INK);option.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(58));lp.setMargins(0,0,0,dp(9));content.addView(option,lp);}
    }
    private void answer(int selected,int correct,String question){
        if(selected==correct) quizScore++;
        else {
            String old=prefs.getString("mistakes","");
            if(!old.contains(question)) prefs.edit().putString("mistakes",old+question+"\n").apply();
            spendForestHeart();
        }
        quizIndex++;
        if(quizIndex<3) showQuestion(); else showResult();
    }
    private void showResult() {
        boolean perfect = quizScore == 3;
        if (perfect) completeLevel13Mission("level_1_3_practice");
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

    private void showPhotoQuestion() {
        LinearLayout content = page(tr("扫描", "Scan", "Pindai"), true);
        content.addView(text(tr("拍下或选择一道题，布迪会识别题目并分步骤讲解。", "Take or choose a problem and Budi will explain it step by step.", "Ambil atau pilih foto soal dan Budi akan menjelaskannya bertahap."), 14, MUTED, false));
        content.addView(space(13));

        questionPhotoPreview = new ImageView(this);
        questionPhotoPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        questionPhotoPreview.setBackground(rounded(Color.rgb(231, 242, 235), 20));
        if (questionPhotoBitmap != null) questionPhotoPreview.setImageBitmap(questionPhotoBitmap);
        else questionPhotoPreview.setImageResource(android.R.drawable.ic_menu_camera);
        content.addView(questionPhotoPreview, new LinearLayout.LayoutParams(-1, dp(240)));
        content.addView(space(10));

        LinearLayout sourceButtons = row();
        Button camera = button(tr("📷  拍照", "📷  Camera", "📷  Kamera"), view -> {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if (intent.resolveActivity(getPackageManager()) != null) startActivityForResult(intent, REQUEST_CAPTURE_QUESTION);
            else toast(tr("没有可用的相机应用", "No camera app is available", "Aplikasi kamera tidak tersedia"));
        });
        Button gallery = button(tr("🖼  从相册选择", "🖼  Choose photo", "🖼  Pilih foto"), view -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE); intent.setType("image/*");
            startActivityForResult(intent, REQUEST_PICK_QUESTION);
        });
        LinearLayout.LayoutParams sourceButtonParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        sourceButtonParams.setMargins(0, 0, dp(5), 0); sourceButtons.addView(camera, sourceButtonParams);
        LinearLayout.LayoutParams galleryParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        galleryParams.setMargins(dp(5), 0, 0, 0); sourceButtons.addView(gallery, galleryParams);
        content.addView(sourceButtons); content.addView(space(12));

        questionPhotoPrompt = new EditText(this);
        questionPhotoPrompt.setHint(tr("可以补充：请解答图片中的题目", "Optional: Please solve the problem in the image", "Opsional: Tolong jawab soal pada gambar"));
        questionPhotoPrompt.setTextColor(INK); questionPhotoPrompt.setHintTextColor(MUTED);
        questionPhotoPrompt.setBackground(rounded(Color.WHITE, 15)); pad(questionPhotoPrompt, 13, 9);
        content.addView(questionPhotoPrompt, new LinearLayout.LayoutParams(-1, dp(64)));
        content.addView(space(9));

        questionPhotoAnswer = text("", 14, INK, false);
        questionPhotoAnswer.setBackground(rounded(Color.WHITE, 16)); pad(questionPhotoAnswer, 14, 12);
        questionPhotoAnswer.setVisibility(View.GONE);
        String submitLabel = tr("让布迪解答", "Ask Budi to solve it", "Minta Budi menjawab");
        questionPhotoSubmit = button(submitLabel, view -> {
            if (questionPhotoBitmap == null) {
                toast(tr("请先拍照或选择题目图片", "Take or choose a photo first", "Ambil atau pilih foto terlebih dahulu"));
                return;
            }
            if (!QwenVisionClient.isConfigured()) {
                toast(tr("尚未配置 Qwen 密钥", "Qwen key is not configured", "Kunci Qwen belum dikonfigurasi"));
                return;
            }
            String prompt = questionPhotoPrompt.getText().toString().trim();
            if (prompt.isEmpty()) prompt = tr("请识别并分步骤解答图片中的题目。", "Identify and solve the problem step by step.", "Kenali dan jawab soal pada gambar secara bertahap.");
            final String submittedQuestion = prompt;
            questionPhotoSubmit.setEnabled(false); questionPhotoPrompt.setEnabled(false);
            questionPhotoSubmit.setText(tr("正在识题…", "Reading the problem…", "Membaca soal…"));
            questionPhotoAnswer.setText(tr("图片正在发送给 Qwen 进行识别和解答…", "Sending the image to Qwen for analysis…", "Mengirim gambar ke Qwen untuk dianalisis…"));
            questionPhotoAnswer.setVisibility(View.VISIBLE);
            QwenVisionClient.answer(questionPhotoBitmap, submittedQuestion, lang, new QwenVisionClient.Callback() {
                @Override public void onSuccess(String answer) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed() || questionPhotoAnswer == null || !questionPhotoAnswer.isAttachedToWindow()) return;
                        LearningHistoryStore.add(prefs, "photo", submittedQuestion, answer);
                        questionPhotoAnswer.setText(answer);
                        questionPhotoSubmit.setEnabled(true); questionPhotoPrompt.setEnabled(true); questionPhotoSubmit.setText(submitLabel);
                    });
                }

                @Override public void onError(String message) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed() || questionPhotoAnswer == null || !questionPhotoAnswer.isAttachedToWindow()) return;
                        questionPhotoAnswer.setText(tr("暂时无法识别，请检查图片、网络或 API Host 后重试。", "Unable to analyze it. Check the image, network, or API Host and try again.", "Belum dapat menganalisis. Periksa gambar, jaringan, atau API Host.") + "\n" + message);
                        questionPhotoSubmit.setEnabled(true); questionPhotoPrompt.setEnabled(true); questionPhotoSubmit.setText(submitLabel);
                    });
                }
            });
        });
        content.addView(questionPhotoSubmit, new LinearLayout.LayoutParams(-1, dp(54)));
        content.addView(space(9)); content.addView(questionPhotoAnswer);
        content.addView(space(8));
        content.addView(text(tr("隐私提示：所选图片会发送到阿里云 Qwen 服务进行分析，请勿上传包含个人隐私的信息。", "Privacy: the selected image is sent to Alibaba Cloud Qwen for analysis. Do not upload personal information.", "Privasi: gambar dikirim ke Alibaba Cloud Qwen untuk dianalisis. Jangan unggah informasi pribadi."), 11, MUTED, false));
        content.addView(space(18));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        try {
            Bitmap image = null;
            if (requestCode == REQUEST_CAPTURE_QUESTION && data != null && data.getExtras() != null) {
                Object thumbnail = data.getExtras().get("data");
                if (thumbnail instanceof Bitmap) image = (Bitmap) thumbnail;
            } else if (requestCode == REQUEST_PICK_QUESTION && data != null && data.getData() != null) {
                image = decodeQuestionImage(data.getData());
            }
            if (image == null) {
                toast(tr("没有读取到图片，请重试", "No image was received. Try again.", "Gambar tidak terbaca. Coba lagi."));
                return;
            }
            questionPhotoBitmap = resizeQuestionImage(image, 1600);
            if (questionPhotoPreview != null && questionPhotoPreview.isAttachedToWindow()) {
                questionPhotoPreview.setImageBitmap(questionPhotoBitmap);
            }
        } catch (Exception error) {
            toast(tr("图片读取失败", "Unable to read the image", "Gagal membaca gambar") + ": " + error.getMessage());
        }
    }

    private Bitmap decodeQuestionImage(Uri uri) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            return ImageDecoder.decodeBitmap(source, (decoder, info, imageSource) -> {
                int longest = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                decoder.setTargetSampleSize(Math.max(1, longest / 1800));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        }
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(input);
        }
    }

    private Bitmap resizeQuestionImage(Bitmap source, int maxSide) {
        int width = source.getWidth(), height = source.getHeight();
        int longest = Math.max(width, height);
        if (longest <= maxSide) return source;
        float scale = maxSide / (float) longest;
        return Bitmap.createScaledBitmap(source, Math.round(width * scale), Math.round(height * scale), true);
    }

    private void showPlan() { showPlan(0); }

    private void showPlan(int monthOffset) {
        Calendar month = Calendar.getInstance();
        month.set(Calendar.DAY_OF_MONTH, 1); month.add(Calendar.MONTH, monthOffset);
        Calendar today = Calendar.getInstance();
        boolean currentMonth = month.get(Calendar.YEAR) == today.get(Calendar.YEAR)
            && month.get(Calendar.MONTH) == today.get(Calendar.MONTH);
        showPlan(monthOffset, currentMonth ? today.get(Calendar.DAY_OF_MONTH) : 1);
    }

    private void showPlan(int monthOffset, int selectedDay) {
        LinearLayout content = page(tr("学习计划", "Learning Plan", "Rencana Belajar"), false, 1);
        Calendar shownMonth = Calendar.getInstance();
        shownMonth.set(Calendar.DAY_OF_MONTH, 1);
        shownMonth.add(Calendar.MONTH, monthOffset);
        selectedDay = Math.max(1, Math.min(shownMonth.getActualMaximum(Calendar.DAY_OF_MONTH), selectedDay));
        final int chosenDay = selectedDay;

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
            boolean isSelected = day == chosenDay;
            boolean isToday = shownMonth.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && shownMonth.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                && day == today.get(Calendar.DAY_OF_MONTH);
            if (isSelected) {
                date.setTextColor(Color.WHITE);
                date.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                date.setBackground(rounded(PURPLE, 18));
            } else if (isToday) {
                date.setTextColor(PURPLE);
                date.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                date.setBackground(rounded(Color.rgb(229, 248, 222), 18));
            }
            final int clickedDay = day;
            date.setOnClickListener(view -> showPlan(monthOffset, clickedDay));
            calendar.addView(date, calendarCellParams(dp(46)));
        }
        calendarCard.addView(calendar, new LinearLayout.LayoutParams(-1, -2));
        content.addView(calendarCard);

        Calendar selectedDate = (Calendar) shownMonth.clone(); selectedDate.set(Calendar.DAY_OF_MONTH, chosenDay);
        boolean selectedIsToday = selectedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR)
            && selectedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH)
            && selectedDate.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH);
        String selectedLabel = new SimpleDateFormat(lang.equals("zh") ? "M月d日" : lang.equals("id") ? "d MMM" : "MMM d", locale).format(selectedDate.getTime());
        String scheduleTitle = selectedIsToday
            ? tr("今日安排", "Today's plan", "Rencana hari ini")
            : tr(selectedLabel + "安排", selectedLabel + " plan", "Rencana " + selectedLabel);
        content.addView(text(scheduleTitle, 17, INK, true));
        content.addView(space(10));
        if (selectedIsToday) {
            LinearLayout lesson = card();
            lesson.addView(text(tr("数学 · 勾股定理", "Math · Pythagorean theorem", "Matematika · Teorema Pythagoras"), 17, INK, true));
            lesson.addView(text(tr("完成教学视频和随堂练习", "Complete the lesson video and practice", "Selesaikan video pelajaran dan latihan"), 13, MUTED, false));
            content.addView(lesson);
        } else {
            LinearLayout emptyPlan = card(); emptyPlan.setGravity(Gravity.CENTER);
            TextView emptyIcon = text("🗓", 30, INK, false); emptyIcon.setGravity(Gravity.CENTER); emptyPlan.addView(emptyIcon);
            TextView emptyText = text(tr("这一天暂无学习安排", "No learning plan for this day", "Belum ada rencana belajar untuk hari ini"), 14, MUTED, true);
            emptyText.setGravity(Gravity.CENTER); emptyPlan.addView(emptyText); content.addView(emptyPlan);
        }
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

        JSONArray history = LearningHistoryStore.recent(prefs);
        content.addView(text(tr("最近问过的问题", "Recent questions", "Pertanyaan terbaru"), 19, INK, true));
        content.addView(space(9));
        if (history.length() == 0) {
            LinearLayout empty = card();
            empty.addView(text(tr("还没有问答记录", "No question history yet", "Belum ada riwayat pertanyaan"), 15, MUTED, true));
            empty.addView(text(tr("在视频学习或拍照搜题中完成提问后，会自动出现在这里。", "Completed video and photo questions will appear here.", "Pertanyaan video dan foto akan muncul di sini."), 12, MUTED, false));
            content.addView(empty);
        } else {
            int visibleCount = Math.min(5, history.length());
            Locale locale = lang.equals("en") ? Locale.ENGLISH : lang.equals("id") ? new Locale("id", "ID") : Locale.CHINA;
            SimpleDateFormat timeFormat = new SimpleDateFormat("MM-dd HH:mm", locale);
            for (int index = 0; index < visibleCount; index++) {
                JSONObject record = history.optJSONObject(index);
                if (record == null) continue;
                String source = record.optString("source");
                String sourceLabel = source.equals("photo")
                    ? tr("📷 拍照搜题", "📷 Photo question", "📷 Pertanyaan foto")
                    : tr("▶ 视频问答", "▶ Video question", "▶ Pertanyaan video");
                String time = timeFormat.format(new java.util.Date(record.optLong("createdAt", 0)));
                LinearLayout recent = card();
                LinearLayout recentHeading = row();
                recentHeading.addView(text(sourceLabel, 12, PURPLE, true), new LinearLayout.LayoutParams(0, -2, 1));
                recentHeading.addView(text(time, 11, MUTED, false)); recent.addView(recentHeading); recent.addView(space(7));
                recent.addView(text(record.optString("question"), 15, INK, true));
                content.addView(recent);
            }
        }

        content.addView(text(tr("AI 学习分析", "AI learning analysis", "Analisis belajar AI"), 19, INK, true));
        content.addView(space(9));
        LinearLayout analysisCard = card();
        analysisCard.setBackground(gradient(Color.rgb(229, 247, 224), Color.rgb(232, 246, 253), 20));
        analysisCard.addView(text(tr("布迪学习顾问", "Budi Learning Coach", "Budi Pelatih Belajar"), 18, INK, true));
        analysisCard.addView(text(tr("根据最近问答和错题生成优势、薄弱点与练习建议。", "Uses recent questions and mistakes to find strengths, gaps, and practice needs.", "Menggunakan pertanyaan dan kesalahan terbaru untuk menemukan kelebihan dan kebutuhan latihan."), 12, MUTED, false));
        analysisCard.addView(space(11));
        LinearLayout analysisContent = column();
        String cachedAnalysis = prefs.getString("learning_ai_review", "");
        if (cachedAnalysis.isEmpty()) {
            analysisContent.addView(text(tr("点击下方按钮生成本次学习分析。", "Tap below to generate a learning analysis.", "Ketuk tombol di bawah untuk membuat analisis."), 13, MUTED, false));
        } else {
            renderLearningAnalysis(analysisContent, cachedAnalysis);
        }
        analysisCard.addView(analysisContent); analysisCard.addView(space(12));
        String analysisLabel = cachedAnalysis.isEmpty()
            ? tr("生成学习分析", "Generate analysis", "Buat analisis")
            : tr("重新生成", "Regenerate", "Buat ulang");
        Button analyze = button(analysisLabel, null);
        analyze.setEnabled(history.length() > 0);
        analyze.setOnClickListener(view -> {
            if (!DeepSeekClient.isConfigured()) {
                toast(tr("尚未配置 DeepSeek 密钥", "DeepSeek key is not configured", "Kunci DeepSeek belum dikonfigurasi"));
                return;
            }
            analyze.setEnabled(false); analyze.setText(tr("正在分析…", "Analyzing…", "Menganalisis…"));
            analysisContent.removeAllViews();
            analysisContent.addView(text(tr("正在阅读近期学习记录，请稍候…", "Reading recent learning activity…", "Membaca aktivitas belajar terbaru…"), 13, MUTED, false));
            DeepSeekClient.summarizeLearning(
                LearningHistoryStore.analysisInput(prefs),
                prefs.getString("mistakes", ""),
                lang,
                new DeepSeekClient.Callback() {
                    @Override public void onSuccess(String answer) {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed() || !analysisContent.isAttachedToWindow()) return;
                            prefs.edit().putString("learning_ai_review", answer).apply();
                            renderLearningAnalysis(analysisContent, answer);
                            analyze.setEnabled(true); analyze.setText(tr("重新生成", "Regenerate", "Buat ulang"));
                        });
                    }

                    @Override public void onError(String message) {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed() || !analysisContent.isAttachedToWindow()) return;
                            analysisContent.removeAllViews();
                            analysisContent.addView(text(tr("分析失败，请稍后重试。", "Analysis failed. Try again later.", "Analisis gagal. Coba lagi nanti.") + "\n" + message, 13, CORAL, false));
                            analyze.setEnabled(true); analyze.setText(tr("重新生成", "Try again", "Coba lagi"));
                        });
                    }
                });
        });
        analysisCard.addView(analyze, new LinearLayout.LayoutParams(-1, dp(52)));
        analysisCard.addView(space(8));
        analysisCard.addView(text(tr("隐私提示：生成分析时，近期问题、AI 回答和错题会发送给 DeepSeek。", "Privacy: recent questions, AI answers, and mistakes are sent to DeepSeek when generating an analysis.", "Privasi: pertanyaan, jawaban AI, dan kesalahan terbaru dikirim ke DeepSeek saat membuat analisis."), 11, MUTED, false));
        content.addView(analysisCard);

        content.addView(text(tr("学科进度", "Subject progress", "Progres mata pelajaran"), 19, INK, true));
        content.addView(space(9));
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

    private void renderLearningAnalysis(LinearLayout target, String rawJson) {
        target.removeAllViews();
        try {
            String cleaned = rawJson.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
            }
            JSONObject analysis = new JSONObject(cleaned);
            target.addView(text(analysis.optString("summary", tr("本次学习分析已生成。", "Your learning analysis is ready.", "Analisis belajarmu sudah siap.")), 14, INK, false));
            addAnalysisList(target, tr("🌟 你的优势", "🌟 Strengths", "🌟 Kelebihanmu"), analysis.optJSONArray("strengths"), Color.rgb(51, 139, 73));
            addAnalysisList(target, tr("🎯 薄弱点", "🎯 Areas to improve", "🎯 Hal yang perlu ditingkatkan"), analysis.optJSONArray("weaknesses"), Color.rgb(218, 113, 53));
            JSONArray practice = analysis.optJSONArray("practice_questions");
            if (practice != null && practice.length() > 0) {
                target.addView(space(12)); target.addView(text(tr("✏️ 建议练习", "✏️ Practice next", "✏️ Latihan berikutnya"), 16, PURPLE, true));
                for (int index = 0; index < practice.length(); index++) {
                    JSONObject item = practice.optJSONObject(index);
                    if (item == null) continue;
                    target.addView(text((index + 1) + ". " + item.optString("question"), 14, INK, true));
                    String hint = item.optString("hint");
                    if (!hint.isEmpty()) target.addView(text(tr("提示：", "Hint: ", "Petunjuk: ") + hint, 12, MUTED, false));
                    target.addView(space(7));
                }
            }
        } catch (Exception error) {
            target.addView(text(rawJson, 13, INK, false));
        }
    }

    private void addAnalysisList(LinearLayout target, String title, JSONArray items, int color) {
        if (items == null || items.length() == 0) return;
        target.addView(space(12)); target.addView(text(title, 16, color, true));
        for (int index = 0; index < items.length(); index++) {
            String item = items.optString(index);
            if (!item.isEmpty()) target.addView(text("• " + item, 13, INK, false));
        }
    }
    private void showMistakes(){LinearLayout content=page(tr("错题本","Mistakes","Soal Salah"),false);String saved=prefs.getString("mistakes","");if(saved.isEmpty()){content.addView(space(60));content.addView(text(tr("还没有错题 🎉","No mistakes yet 🎉","Belum ada soal salah 🎉"),22,INK,true));content.addView(text(tr("完成测验后，答错的题会自动收录在这里。","Wrong quiz answers will appear here.","Jawaban kuis yang salah akan muncul di sini."),14,MUTED,false));}else{for(String question:saved.split("\n")){if(question.isEmpty())continue;LinearLayout c=card();c.addView(text(question,16,INK,true));c.addView(text(tr("勾股定理 · 待复习","Pythagorean theorem · Review needed","Teorema Pythagoras · Perlu ditinjau"),12,Color.rgb(230,112,80),true));content.addView(c);}content.addView(button(tr("清空错题","Clear mistakes","Hapus semua"),v->{prefs.edit().remove("mistakes").apply();showMistakes();}));}}
    private void toast(String message){android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();}
}
