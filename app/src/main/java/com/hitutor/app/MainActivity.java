package com.hitutor.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PURPLE = Color.rgb(101, 101, 224);
    private static final int INK = Color.rgb(38, 42, 61);
    private static final int MUTED = Color.rgb(116, 124, 148);
    private static final int BG = Color.rgb(247, 248, 252);
    private FrameLayout root;
    private SharedPreferences prefs;
    private String lang = "zh";
    private int quizIndex = 0;
    private int quizScore = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("hitutor", MODE_PRIVATE);
        lang = prefs.getString("language", "zh");
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        showHome();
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

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this); b.setText(label); b.setTextSize(14); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackgroundColor(PURPLE); b.setOnClickListener(action); pad(b, 14, 6); return b;
    }

    private LinearLayout card() {
        LinearLayout c = column(); c.setBackgroundColor(Color.WHITE); pad(c, 18, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, dp(14)); c.setLayoutParams(lp); c.setElevation(dp(2));
        return c;
    }

    private LinearLayout page(String title, boolean back) {
        root.removeAllViews();
        LinearLayout shell = column(); shell.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        LinearLayout top = row(); top.setBackgroundColor(Color.WHITE); pad(top, 16, 9);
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
        LinearLayout nav = row(); nav.setGravity(Gravity.CENTER); nav.setBackgroundColor(Color.WHITE); pad(nav, 8, 7);
        String[] names = {tr("首页","Home","Beranda"), tr("我的学习","Learning","Belajar"), tr("错题本","Mistakes","Soal Salah")};
        Runnable[] actions = {this::showHome, this::showLearning, this::showMistakes};
        for (int i=0;i<names.length;i++) { final int x=i; Button b=button(names[i],v->actions[x].run()); b.setTextColor(MUTED); b.setBackgroundColor(Color.TRANSPARENT); nav.addView(b,new LinearLayout.LayoutParams(0,dp(52),1)); }
        return nav;
    }

    private String tr(String zh, String en, String id) { return lang.equals("en") ? en : lang.equals("id") ? id : zh; }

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

        LinearLayout streak=card(); streak.addView(text(tr("连续学习 7 天 🔥","7-day learning streak 🔥","Belajar 7 hari berturut-turut 🔥"),16,INK,true)); streak.addView(text(tr("本周完成 4 个知识点，继续保持！","4 topics completed this week—keep going!","4 topik selesai minggu ini—lanjutkan!"),12,MUTED,false)); content.addView(streak);
        content.addView(text(tr("学习工具","Learning tools","Fitur belajar"),19,INK,true)); content.addView(space(10));
        LinearLayout tools=row(); String[] toolNames={tr("拍照答题","Snap & Solve","Foto & Jawab"),tr("学习笔记","Notes","Catatan"),tr("练习题","Practice","Latihan")};
        for(String name:toolNames){Button b=button(name,v->toast(tr("功能开发中","Coming soon","Segera hadir"))); b.setTextColor(PURPLE); b.setBackgroundColor(Color.WHITE); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(64),1);lp.setMargins(dp(3),0,dp(3),0);tools.addView(b,lp);} content.addView(tools); content.addView(space(24));
        content.addView(text(tr("推荐课程","Recommended course","Kursus rekomendasi"),20,INK,true)); content.addView(space(10));
        LinearLayout course=card(); course.addView(text(tr("数学 · 一年级","Math · Grade 1","Matematika · Kelas 1"),12,PURPLE,true)); course.addView(text(tr("勾股定理：从概念到应用","Pythagorean Theorem: Basics to Practice","Teorema Pythagoras: Dasar hingga Praktik"),18,INK,true)); course.addView(text(tr("王老师 · 12 分钟 · 中文字幕","Ms. Wang · 12 min · English subtitles","Bu Wang · 12 menit · Subtitle Indonesia"),12,MUTED,false)); course.addView(space(12)); course.addView(button(tr("开始学习 →","Start lesson →","Mulai belajar →"),v->showLesson())); content.addView(course);
    }

    private void showLesson() {
        LinearLayout content=page(tr("视频学习","Video Lesson","Pelajaran Video"),true);
        TextView title=text(tr("勾股定理","Pythagorean Theorem","Teorema Pythagoras"),24,INK,true); content.addView(title); content.addView(space(8));
        VideoView video=new VideoView(this); video.setVideoURI(Uri.parse("android.resource://"+getPackageName()+"/"+R.raw.pythagorean_theorem));
        int subtitleRes = lang.equals("en") ? R.raw.pythagorean_theorem_en : lang.equals("id") ? R.raw.pythagorean_theorem_id : R.raw.pythagorean_theorem_zh;
        String subtitleLang = lang.equals("zh") ? "zh-CN" : lang;
        try {
            video.addSubtitleSource(getResources().openRawResource(subtitleRes), MediaFormat.createSubtitleFormat(MediaFormat.MIMETYPE_TEXT_VTT, subtitleLang));
        } catch (Exception ignored) {
            toast(tr("字幕加载失败","Unable to load subtitles","Subtitle gagal dimuat"));
        }
        video.setMediaController(new android.widget.MediaController(this)); video.setOnCompletionListener(mp->toast(tr("课程完成，可以开始测试了","Lesson complete—ready for the quiz","Pelajaran selesai—siap untuk kuis"))); content.addView(video,new LinearLayout.LayoutParams(-1,dp(230))); content.addView(space(14));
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
