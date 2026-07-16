"use client";

import { cloneElement, isValidElement, useEffect, useMemo, useRef, useState, type ReactNode } from "react";

type Screen = "home" | "learning" | "catalog" | "lesson" | "quiz";
type Message = { role: "assistant" | "user"; text: string };
type Locale = "zh" | "en" | "id";

const translations: Record<Exclude<Locale, "zh">, Record<string, string>> = {
  en: {
    "小知同学": "Xiaozhi", "小知": "Xiaozhi", "王老师": "Ms. Wang", "Maria 老师": "Ms. Maria", "Aditya 老师": "Mr. Aditya", "陈老师": "Ms. Chen",
    "印尼马尼拉小学数学一年级": "Indonesia Primary School Grade 1 Math", "印尼马尼拉小学英语一年级": "Indonesia Primary School Grade 1 English",
    "印尼马尼拉小学科学一年级": "Indonesia Primary School Grade 1 Science", "印尼马尼拉小学语文一年级": "Indonesia Primary School Grade 1 Chinese",
    "小学一年级数学": "Grade 1 Math", "小学一年级英语": "Grade 1 English", "小学一年级科学": "Grade 1 Science", "小学一年级语文": "Grade 1 Chinese",
    "物理": "Physics", "化学": "Chemistry", "中文": "Chinese", "山 · 水 · 人": "Mountain · Water · People", "已学习 5 个知识点": "5 topics learned",
    "勾股定理基本概念": "Pythagorean theorem basics", "直角三角形边长计算": "Calculating right-triangle sides", "勾股数组识别": "Recognizing Pythagorean triples",
    "勾股定理的逆定理": "Converse of the Pythagorean theorem", "实际场景综合应用": "Real-world applications",
    "数字与图形": "Numbers and Shapes", "加法与减法": "Addition and Subtraction", "认识长度": "Understanding Length",
    "字母与发音": "Letters and Pronunciation", "日常问候": "Everyday Greetings", "颜色与数字": "Colors and Numbers", "家庭成员": "Family Members",
    "认识植物": "Getting to Know Plants", "动物的家": "Animal Homes", "天气变化": "Weather Changes", "我的身体": "My Body",
    "拼音启蒙": "Pinyin Basics", "看图识字": "Learning Characters with Pictures", "古诗入门": "Classical Poetry Basics", "表达与阅读": "Expression and Reading",
    "在直角三角形中，两条直角边分别为 3 和 4，斜边长是多少？": "A right triangle has legs of 3 and 4. What is its hypotenuse?",
    "一个直角三角形的斜边长为 13，一条直角边长为 5，另一条直角边长是多少？": "A right triangle has a hypotenuse of 13 and one leg of 5. How long is the other leg?",
    "以下哪组数可以作为直角三角形的三边长？": "Which set can be the side lengths of a right triangle?",
    "根据 a² + b² = c²，3² + 4² = 25。": "Using a² + b² = c², 3² + 4² = 25.", "另一条直角边² = 13² − 5² = 144。": "The other leg² = 13² − 5² = 144.",
    "验证较短两边的平方和是否等于最长边的平方。": "Check whether the squares of the two shorter sides equal the square of the longest side.",
    "勾股定理只能用于直角三角形吗？": "Can the Pythagorean theorem only be used with right triangles?", "可以再讲一个例题吗？": "Can you show another example?",
    "一年级": "Grade 1", "共 4 小节": "4 sections", "已有": "", "已学习 18%": "18% completed", "本节": "This lesson",
    "语言": "Language", "选择语言": "Choose language", "选择教育分类": "Choose education category", "主导航": "Main navigation", "学习功能": "Learning tools", "AI 学习工具": "AI learning tools",
    "查看课程目录": "View course outline", "你的浏览器暂不支持视频播放。": "Your browser does not support video playback.", "更多": "More", "发送消息": "Send message", "文": "C",
    "教材广告示例": "Sample textbook advertisement", "一年级数学教材、积木和算盘": "Grade 1 math books, blocks, and an abacus", "课程": "Course",
    "当前为功能演示": "Feature demo", "暂不支持实际对话": "Live chat is not available yet", "已积累 26 个小红花": "26 reward flowers collected", "小红花积累": "Reward flowers",
    "今天也要保持好奇": "Stay curious today",
    "你好，小知同学": "Hello, Xiaozhi",
    "选择一种学习方式，开启今天的进步吧。": "Choose a way to learn and make progress today.",
    "连续学习天数": "day learning streak",
    "拍照答题": "Snap & Solve", "拍下题目，快速获取解题思路": "Take a photo and get a clear solution",
    "学习笔记": "Study Notes", "记录重点，构建你的知识体系": "Capture key ideas and build your knowledge",
    "练习题": "Practice", "专项训练，巩固薄弱知识点": "Target weak areas with focused practice",
    "学习社区": "Community", "和同学一起讨论、分享进步": "Discuss and share progress with classmates",
    "首页": "Home", "我的学习": "My Learning", "错题本": "Mistakes", "教育分类": "Education",
    "成人教育": "Adult Learning", "学生教育": "Student Learning", "成人技能": "Career Skills", "选择学段": "Choose level",
    "小学": "Primary", "初中": "Junior High", "高中": "Senior High", "大学": "University", "年级": "Grade",
    "订阅以解锁更多": "Subscribe to unlock more", "为你精选": "Selected for you", "推荐课程": "Recommended Courses", "查看全部": "View all",
    "数学": "Math", "英语": "English", "科学": "Science", "语文": "Chinese",
    "老师": "Teacher", "人学习": " learners", "数学启蒙": "Math Basics", "英语启蒙": "English Basics", "科学探索": "Science Discovery", "阅读启蒙": "Reading Basics",
    "示例广告 · 新学期特惠": "Sample ad · Back-to-school offer", "一年级数学实体教材套装": "Grade 1 Math Learning Kit",
    "教材、练习册与亲子教具一次配齐，让知识看得见、摸得着。": "Textbooks, workbooks and hands-on learning tools in one kit.",
    "立即选购": "Shop now", "限时体验价": "Limited offer", "包邮到家": "Free delivery",
    "学习成长档案": "Learning Profile", "了解你的知识掌握情况，继续保持进步。": "See what you have mastered and keep improving.",
    "数据更新于今天": "Updated today", "当前综合评分": "Overall grade", "表现优秀": "Excellent performance",
    "本周完成 4 个知识点，继续保持！": "You completed 4 topics this week—keep it up!", "等级分布": "Grade scale",
    "根据知识掌握度综合评定": "Based on overall mastery", "综合得分": "Overall score", "个学科": " subjects", "学科掌握情况": "Subject Mastery",
    "知识点状态会根据你的学习和测试结果更新": "Topic status updates as you learn and take quizzes.", "已学习": "Learned", "个知识点": " topics",
    "暂无学习记录": "No learning history", "已掌握": "Mastered", "待掌握": "To master", "前往复习": "Review", "还未学习": "Not started",
    "开始第一节课程，点亮你的知识地图。": "Start your first lesson and light up your knowledge map.", "前往学习": "Start learning",
    "一年级课程": "Grade 1 Courses", "一年级精品课": "Grade 1 Premium Course", "课程目录": "Course Outline", "循序渐进学习": "Learn step by step",
    "完成当前课程后，观看广告即可继续解锁后续内容。": "Complete this lesson and watch an ad to unlock more.", "知识点": "Topic",
    "可免费观看": "Free to watch", "订阅专享": "Subscribers only", "分钟": " min", "配套练习": "Practice included", "尚未解锁": "Locked",
    "本节内容已锁定": "This lesson is locked", "看广告解锁": "Watch ad to unlock", "开始学习": "Start lesson",
    "收藏": "Save", "分享": "Share", "课程简介": "Overview", "学习资料": "Resources", "本节你将学会": "In this lesson you will learn",
    "理解勾股定理的基本概念与几何意义": "Understand the Pythagorean theorem and its geometric meaning",
    "掌握勾股定理的计算方法": "Use the Pythagorean theorem in calculations", "能够运用定理解决简单的实际问题": "Apply the theorem to simple real-world problems",
    "随时为你答疑": "Here whenever you need help", "你可以边看视频边提问": "Ask questions while watching",
    "输入你的问题…": "Type your question…", "AI 回答仅供参考，请结合课程内容判断": "AI answers are for reference; check them against the lesson.",
    "课后小测": "Lesson Quiz", "勾股定理知识检测": "Pythagorean Theorem Check", "通过 3 道题，看看你掌握得怎么样": "Answer 3 questions to check your mastery",
    "退出测试": "Exit quiz", "第": "Question ", "题": "", "单选题": "Single choice", "请选择一个答案": "Choose an answer",
    "已选择答案，可进入下一题": "Answer selected", "下一题": "Next", "提交答案": "Submit", "测试完成": "Quiz complete",
    "太棒了，全部答对！": "Perfect—all correct!", "掌握得不错，继续加油！": "Great work—keep going!", "再复习一下，你会进步的！": "Review once more and you will improve!",
    "分": " points", "答对": "Correct", "答错": "Wrong", "总题数": "Total", "再测一次": "Try again", "返回首页": "Back home",
    "本节已学完": "Lesson complete", "要来检验一下学习成果吗？": "Ready to check what you learned?", "3 道精选题目，预计用时 2 分钟。": "3 questions, about 2 minutes.",
    "完成后即可查看你的掌握情况。": "See your mastery when you finish.", "开始测试": "Start quiz", "暂时不用，继续学习": "Not now, keep learning",
    "Tutor 小助手": "Tutor Assistant", "在线": "Online", "我是 Tutor 小助手。今天想学习什么内容？我会一直在这里陪你。": "I'm your Tutor Assistant. What would you like to learn today?",
    "当前为功能演示，暂不支持实际对话。": "This demo assistant does not support live chat yet.", "打开 Tutor 小助手": "Open Tutor Assistant", "关闭": "Close", "搜索": "Search",
    "勾股定理": "Pythagorean Theorem", "直角三角形": "right triangle", "斜边": "hypotenuse", "一条直角边": "one leg", "另一条直角边": "the other leg",
  },
  id: {
    "小知同学": "Xiaozhi", "小知": "Xiaozhi", "王老师": "Bu Wang", "Maria 老师": "Bu Maria", "Aditya 老师": "Pak Aditya", "陈老师": "Bu Chen",
    "印尼马尼拉小学数学一年级": "Matematika Kelas 1 SD Indonesia", "印尼马尼拉小学英语一年级": "Bahasa Inggris Kelas 1 SD Indonesia",
    "印尼马尼拉小学科学一年级": "Sains Kelas 1 SD Indonesia", "印尼马尼拉小学语文一年级": "Bahasa Mandarin Kelas 1 SD Indonesia",
    "小学一年级数学": "Matematika Kelas 1 SD", "小学一年级英语": "Bahasa Inggris Kelas 1 SD", "小学一年级科学": "Sains Kelas 1 SD", "小学一年级语文": "Bahasa Mandarin Kelas 1 SD",
    "物理": "Fisika", "化学": "Kimia", "中文": "Bahasa Mandarin", "山 · 水 · 人": "Gunung · Air · Manusia", "已学习 5 个知识点": "5 topik dipelajari",
    "勾股定理基本概念": "Dasar teorema Pythagoras", "直角三角形边长计算": "Menghitung sisi segitiga siku-siku", "勾股数组识别": "Mengenali tripel Pythagoras",
    "勾股定理的逆定理": "Kebalikan teorema Pythagoras", "实际场景综合应用": "Penerapan dalam kehidupan nyata",
    "数字与图形": "Angka dan Bentuk", "加法与减法": "Penjumlahan dan Pengurangan", "认识长度": "Mengenal Panjang",
    "字母与发音": "Huruf dan Pelafalan", "日常问候": "Salam Sehari-hari", "颜色与数字": "Warna dan Angka", "家庭成员": "Anggota Keluarga",
    "认识植物": "Mengenal Tumbuhan", "动物的家": "Habitat Hewan", "天气变化": "Perubahan Cuaca", "我的身体": "Tubuhku",
    "拼音启蒙": "Dasar Pinyin", "看图识字": "Mengenal Hanzi lewat Gambar", "古诗入门": "Dasar Puisi Klasik", "表达与阅读": "Ekspresi dan Membaca",
    "在直角三角形中，两条直角边分别为 3 和 4，斜边长是多少？": "Segitiga siku-siku memiliki sisi 3 dan 4. Berapa panjang sisi miringnya?",
    "一个直角三角形的斜边长为 13，一条直角边长为 5，另一条直角边长是多少？": "Sisi miring segitiga siku-siku adalah 13 dan satu sisinya 5. Berapa sisi lainnya?",
    "以下哪组数可以作为直角三角形的三边长？": "Kelompok angka mana yang dapat menjadi sisi segitiga siku-siku?",
    "根据 a² + b² = c²，3² + 4² = 25。": "Dengan a² + b² = c², 3² + 4² = 25.", "另一条直角边² = 13² − 5² = 144。": "Sisi lainnya² = 13² − 5² = 144.",
    "验证较短两边的平方和是否等于最长边的平方。": "Periksa apakah jumlah kuadrat dua sisi pendek sama dengan kuadrat sisi terpanjang.",
    "勾股定理只能用于直角三角形吗？": "Apakah teorema Pythagoras hanya berlaku pada segitiga siku-siku?", "可以再讲一个例题吗？": "Bisakah berikan contoh lain?",
    "一年级": "Kelas 1", "共 4 小节": "4 bagian", "已有": "", "已学习 18%": "18% selesai", "本节": "Pelajaran ini",
    "语言": "Bahasa", "选择语言": "Pilih bahasa", "选择教育分类": "Pilih kategori pendidikan", "主导航": "Navigasi utama", "学习功能": "Fitur belajar", "AI 学习工具": "Fitur belajar AI",
    "查看课程目录": "Lihat daftar pelajaran", "你的浏览器暂不支持视频播放。": "Browser Anda tidak mendukung pemutaran video.", "更多": "Lainnya", "发送消息": "Kirim pesan", "文": "M",
    "教材广告示例": "Contoh iklan buku", "一年级数学教材、积木和算盘": "Buku matematika kelas 1, balok, dan sempoa", "课程": "Kursus",
    "当前为功能演示": "Demo fitur", "暂不支持实际对话": "Percakapan langsung belum tersedia", "已积累 26 个小红花": "26 bunga penghargaan terkumpul", "小红花积累": "Bunga penghargaan",
    "今天也要保持好奇": "Tetaplah ingin tahu hari ini", "你好，小知同学": "Halo, Xiaozhi",
    "选择一种学习方式，开启今天的进步吧。": "Pilih cara belajar dan mulailah berkembang hari ini.", "连续学习天数": "hari belajar berturut-turut",
    "拍照答题": "Foto & Jawab", "拍下题目，快速获取解题思路": "Foto soal dan dapatkan langkah penyelesaian",
    "学习笔记": "Catatan Belajar", "记录重点，构建你的知识体系": "Catat poin penting dan bangun pengetahuanmu",
    "练习题": "Latihan", "专项训练，巩固薄弱知识点": "Latih bagian yang masih lemah", "学习社区": "Komunitas Belajar",
    "和同学一起讨论、分享进步": "Diskusi dan berbagi kemajuan bersama teman",
    "首页": "Beranda", "我的学习": "Belajar Saya", "错题本": "Buku Kesalahan", "教育分类": "Kategori Pendidikan",
    "成人教育": "Pendidikan Dewasa", "学生教育": "Pendidikan Siswa", "成人技能": "Keahlian Dewasa", "选择学段": "Pilih jenjang",
    "小学": "SD", "初中": "SMP", "高中": "SMA", "大学": "Universitas", "年级": "Kelas",
    "订阅以解锁更多": "Berlangganan untuk membuka lebih banyak", "为你精选": "Pilihan untukmu", "推荐课程": "Kursus Rekomendasi", "查看全部": "Lihat semua",
    "数学": "Matematika", "英语": "Bahasa Inggris", "科学": "Sains", "语文": "Bahasa Mandarin", "老师": "Guru", "人学习": " pelajar",
    "数学启蒙": "Dasar Matematika", "英语启蒙": "Dasar Bahasa Inggris", "科学探索": "Eksplorasi Sains", "阅读启蒙": "Dasar Membaca",
    "示例广告 · 新学期特惠": "Contoh iklan · Promo semester baru", "一年级数学实体教材套装": "Paket Matematika Kelas 1",
    "教材、练习册与亲子教具一次配齐，让知识看得见、摸得着。": "Buku, lembar latihan, dan alat belajar dalam satu paket.", "立即选购": "Beli sekarang", "限时体验价": "Harga promo", "包邮到家": "Gratis ongkir",
    "学习成长档案": "Profil Perkembangan", "了解你的知识掌握情况，继续保持进步。": "Lihat penguasaanmu dan terus berkembang.", "数据更新于今天": "Diperbarui hari ini",
    "当前综合评分": "Nilai keseluruhan", "表现优秀": "Hasil sangat baik", "本周完成 4 个知识点，继续保持！": "Kamu menyelesaikan 4 topik minggu ini—lanjutkan!",
    "等级分布": "Skala nilai", "根据知识掌握度综合评定": "Berdasarkan penguasaan keseluruhan", "综合得分": "Skor keseluruhan", "个学科": " mata pelajaran",
    "学科掌握情况": "Penguasaan Mata Pelajaran", "知识点状态会根据你的学习和测试结果更新": "Status topik diperbarui dari pembelajaran dan kuis.",
    "已学习": "Dipelajari", "个知识点": " topik", "暂无学习记录": "Belum ada riwayat", "已掌握": "Dikuasai", "待掌握": "Perlu dikuasai", "前往复习": "Tinjau",
    "还未学习": "Belum dimulai", "开始第一节课程，点亮你的知识地图。": "Mulai pelajaran pertama dan bangun peta pengetahuanmu.", "前往学习": "Mulai belajar",
    "一年级课程": "Kursus Kelas 1", "一年级精品课": "Kursus Unggulan Kelas 1", "课程目录": "Daftar Pelajaran", "循序渐进学习": "Belajar langkah demi langkah",
    "完成当前课程后，观看广告即可继续解锁后续内容。": "Selesaikan pelajaran dan tonton iklan untuk membuka materi berikutnya.", "知识点": "Topik",
    "可免费观看": "Gratis ditonton", "订阅专享": "Khusus pelanggan", "分钟": " menit", "配套练习": "Dengan latihan", "尚未解锁": "Terkunci",
    "本节内容已锁定": "Pelajaran ini terkunci", "看广告解锁": "Tonton iklan", "开始学习": "Mulai pelajaran", "收藏": "Simpan", "分享": "Bagikan",
    "课程简介": "Ringkasan", "学习资料": "Materi", "本节你将学会": "Dalam pelajaran ini kamu akan belajar",
    "理解勾股定理的基本概念与几何意义": "Memahami teorema Pythagoras dan makna geometrisnya", "掌握勾股定理的计算方法": "Menggunakan teorema Pythagoras dalam perhitungan",
    "能够运用定理解决简单的实际问题": "Menerapkan teorema pada masalah sederhana", "随时为你答疑": "Siap membantu kapan saja", "你可以边看视频边提问": "Ajukan pertanyaan sambil menonton",
    "输入你的问题…": "Ketik pertanyaanmu…", "AI 回答仅供参考，请结合课程内容判断": "Jawaban AI hanya referensi; cocokkan dengan materi.",
    "课后小测": "Kuis Pelajaran", "勾股定理知识检测": "Tes Teorema Pythagoras", "通过 3 道题，看看你掌握得怎么样": "Jawab 3 soal untuk mengukur pemahamanmu", "退出测试": "Keluar kuis",
    "第": "Soal ", "题": "", "单选题": "Pilihan tunggal", "请选择一个答案": "Pilih satu jawaban", "已选择答案，可进入下一题": "Jawaban dipilih", "下一题": "Berikutnya", "提交答案": "Kirim",
    "测试完成": "Kuis selesai", "太棒了，全部答对！": "Hebat, semuanya benar!", "掌握得不错，继续加油！": "Bagus, teruskan!", "再复习一下，你会进步的！": "Tinjau lagi dan kamu akan berkembang!",
    "分": " poin", "答对": "Benar", "答错": "Salah", "总题数": "Total", "再测一次": "Coba lagi", "返回首页": "Kembali ke beranda",
    "本节已学完": "Pelajaran selesai", "要来检验一下学习成果吗？": "Siap menguji hasil belajarmu?", "3 道精选题目，预计用时 2 分钟。": "3 soal, sekitar 2 menit.",
    "完成后即可查看你的掌握情况。": "Lihat penguasaanmu setelah selesai.", "开始测试": "Mulai kuis", "暂时不用，继续学习": "Nanti saja, lanjut belajar",
    "Tutor 小助手": "Asisten Tutor", "在线": "Online", "我是 Tutor 小助手。今天想学习什么内容？我会一直在这里陪你。": "Saya Asisten Tutor. Apa yang ingin kamu pelajari hari ini?",
    "当前为功能演示，暂不支持实际对话。": "Asisten demo ini belum mendukung percakapan langsung.", "打开 Tutor 小助手": "Buka Asisten Tutor", "关闭": "Tutup", "搜索": "Cari",
    "勾股定理": "Teorema Pythagoras", "直角三角形": "segitiga siku-siku", "斜边": "sisi miring", "一条直角边": "satu sisi siku-siku", "另一条直角边": "sisi siku-siku lainnya",
  },
};

function translateText(text: string, locale: Locale) {
  if (locale === "zh") return text;
  return Object.entries(translations[locale])
    .sort(([a], [b]) => b.length - a.length)
    .reduce((result, [source, target]) => result.replaceAll(source, target), text);
}

function localizeNode(node: ReactNode, locale: Locale): ReactNode {
  if (typeof node === "string") return translateText(node, locale);
  if (Array.isArray(node)) return node.map((child) => localizeNode(child, locale));
  if (!isValidElement(node)) return node;
  const props = node.props as Record<string, unknown>;
  const localizedProps: Record<string, unknown> = {};
  for (const key of ["aria-label", "placeholder", "title", "alt"]) {
    if (typeof props[key] === "string") localizedProps[key] = translateText(props[key] as string, locale);
  }
  if ("children" in props) localizedProps.children = localizeNode(props.children as ReactNode, locale);
  return cloneElement(node, localizedProps);
}

const featureCards = [
  { icon: "▣", title: "拍照答题", desc: "拍下题目，快速获取解题思路", tone: "cyan" },
  { icon: "✎", title: "学习笔记", desc: "记录重点，构建你的知识体系", tone: "violet" },
  { icon: "✓", title: "练习题", desc: "专项训练，巩固薄弱知识点", tone: "orange" },
  { icon: "♧", title: "学习社区", desc: "和同学一起讨论、分享进步", tone: "pink" },
];

const courses = [
  { title: "印尼马尼拉小学数学一年级", subject: "数学", teacher: "王老师 · 小学一年级数学", meta: "12:36", tag: "数学启蒙", cover: "cover-blue", coverText: "1 + 1 = 2" },
  { title: "印尼马尼拉小学英语一年级", subject: "英语", teacher: "Maria 老师 · 小学一年级英语", meta: "15:20", tag: "英语启蒙", cover: "cover-purple", coverText: "A B C" },
  { title: "印尼马尼拉小学科学一年级", subject: "科学", teacher: "Aditya 老师 · 小学一年级科学", meta: "13:42", tag: "科学探索", cover: "cover-green", coverText: "🌱  ☀" },
  { title: "印尼马尼拉小学语文一年级", subject: "语文", teacher: "陈老师 · 小学一年级语文", meta: "16:15", tag: "阅读启蒙", cover: "cover-orange", coverText: "山 · 水 · 人" },
];

const knowledgeBySubject: Record<string, string[]> = {
  数学: ["勾股定理", "数字与图形", "加法与减法", "认识长度"],
  英语: ["字母与发音", "日常问候", "颜色与数字", "家庭成员"],
  科学: ["认识植物", "动物的家", "天气变化", "我的身体"],
  语文: ["拼音启蒙", "看图识字", "古诗入门", "表达与阅读"],
};

const questions = [
  { question: "在直角三角形中，两条直角边分别为 3 和 4，斜边长是多少？", options: ["4", "5", "6", "7"], answer: 1, hint: "根据 a² + b² = c²，3² + 4² = 25。" },
  { question: "一个直角三角形的斜边长为 13，一条直角边长为 5，另一条直角边长是多少？", options: ["8", "10", "12", "14"], answer: 2, hint: "另一条直角边² = 13² − 5² = 144。" },
  { question: "以下哪组数可以作为直角三角形的三边长？", options: ["2、3、4", "5、6、7", "6、8、10", "7、8、9"], answer: 2, hint: "验证较短两边的平方和是否等于最长边的平方。" },
];

const adultEducationOptions = ["Coding", "股票", "TikTok", "视频剪辑", "AI 工具"];
const studentStages = [
  { name: "小学", grades: ["1年级", "2年级", "3年级", "4年级", "5年级", "6年级"] },
  { name: "初中", grades: ["7年级", "8年级", "9年级"] },
  { name: "高中", grades: ["10年级", "11年级", "12年级"] },
  { name: "大学", grades: ["一年级", "二年级", "三年级", "四年级"] },
];

const gradeScale = ["A+", "A", "B", "C", "D", "F"];
const masteredMath = ["勾股定理基本概念", "直角三角形边长计算", "勾股数组识别"];
const learningMath = ["勾股定理的逆定理", "实际场景综合应用"];
const subjects = [
  { name: "数学", icon: "∑", tone: "math", learned: true },
  { name: "语文", icon: "文", tone: "chinese", learned: false },
  { name: "英语", icon: "A", tone: "english", learned: false },
  { name: "物理", icon: "⚛", tone: "physics", learned: false },
  { name: "化学", icon: "⌬", tone: "chemistry", learned: false },
];

function TextbookBanner({ compact = false, locale = "zh" }: { compact?: boolean; locale?: Locale }) {
  return localizeNode((
    <aside className={`textbook-ad ${compact ? "compact" : ""}`} aria-label="教材广告示例">
      <img src="/textbook-banner.png" alt="一年级数学教材、积木和算盘" />
      <div className="ad-copy">
        <span>示例广告 · 新学期特惠</span>
        <h2>一年级数学实体教材套装</h2>
        <p>教材、练习册与亲子教具一次配齐，让知识看得见、摸得着。</p>
        <button type="button">立即选购 <b>→</b></button>
      </div>
      <div className="ad-price"><small>限时体验价</small><strong>¥ 89</strong><span>包邮到家</span></div>
    </aside>
  ), locale);
}

export default function Home() {
  const [locale, setLocale] = useState<Locale>("zh");
  const [screen, setScreen] = useState<Screen>("home");
  const [selectedCourse, setSelectedCourse] = useState(courses[0]);
  const [floatingTutorOpen, setFloatingTutorOpen] = useState(false);
  const [selectedEducation, setSelectedEducation] = useState("教育分类");
  const [educationMenuOpen, setEducationMenuOpen] = useState(false);
  const [educationBranch, setEducationBranch] = useState<"adult" | "student" | null>(null);
  const [schoolBranch, setSchoolBranch] = useState<string | null>(null);
  const [showPrompt, setShowPrompt] = useState(false);
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState("");
  const [isSending, setIsSending] = useState(false);
  const [questionIndex, setQuestionIndex] = useState(0);
  const [answers, setAnswers] = useState<number[]>([]);
  const [selected, setSelected] = useState<number | null>(null);
  const [showResult, setShowResult] = useState(false);
  const videoRef = useRef<HTMLVideoElement>(null);
  const chatEndRef = useRef<HTMLDivElement>(null);
  const educationMenuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const savedLocale = window.localStorage.getItem("hitutor-locale") as Locale | null;
    if (savedLocale === "zh" || savedLocale === "en" || savedLocale === "id") setLocale(savedLocale);
  }, []);

  useEffect(() => {
    document.documentElement.lang = locale === "zh" ? "zh-CN" : locale;
    document.title = locale === "zh" ? "HiTutor · 智能学习空间" : locale === "en" ? "HiTutor · Smart Learning Space" : "HiTutor · Ruang Belajar Cerdas";
    window.localStorage.setItem("hitutor-locale", locale);
    const tracks = videoRef.current?.textTracks;
    if (tracks) {
      for (let index = 0; index < tracks.length; index += 1) {
        tracks[index].mode = tracks[index].language === (locale === "zh" ? "zh-CN" : locale) ? "showing" : "disabled";
      }
    }
  }, [locale]);

  useEffect(() => chatEndRef.current?.scrollIntoView({ behavior: "smooth" }), [messages]);

  useEffect(() => {
    const closeMenu = (event: PointerEvent) => {
      if (!educationMenuRef.current?.contains(event.target as Node)) {
        setEducationMenuOpen(false);
        setEducationBranch(null);
        setSchoolBranch(null);
      }
    };
    document.addEventListener("pointerdown", closeMenu);
    return () => document.removeEventListener("pointerdown", closeMenu);
  }, []);

  const score = useMemo(() => answers.reduce((sum, answer, index) => sum + (answer === questions[index].answer ? 1 : 0), 0), [answers]);

  const openLesson = () => {
    setScreen("lesson");
    setShowPrompt(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const openCourseCatalog = (course: (typeof courses)[number]) => {
    setSelectedCourse(course);
    setScreen("catalog");
    setShowPrompt(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const sendMessage = async () => {
    const text = input.trim();
    if (!text || isSending) return;

    setMessages((current) => [...current, { role: "user", text }]);
    setInput("");
    setIsSending(true);

    try {
      const response = await fetch("/api/chat", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          question: text,
          currentTime: videoRef.current?.currentTime ?? 0,
          locale,
        }),
      });
      const data = (await response.json()) as { answer?: string; error?: string };

      if (!response.ok || !data.answer) {
        throw new Error(data.error ?? "Tutor 暂时无法回答");
      }

      setMessages((current) => [...current, { role: "assistant", text: data.answer as string }]);
    } catch (error) {
      const message = error instanceof Error ? error.message : "Tutor 暂时无法回答，请稍后再试";
      setMessages((current) => [...current, { role: "assistant", text: message }]);
    } finally {
      setIsSending(false);
    }
  };

  const beginQuiz = () => {
    setShowPrompt(false);
    setScreen("quiz");
    setQuestionIndex(0);
    setAnswers([]);
    setSelected(null);
    setShowResult(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const nextQuestion = () => {
    if (selected === null) return;
    const nextAnswers = [...answers, selected];
    setAnswers(nextAnswers);
    if (questionIndex === questions.length - 1) {
      setShowResult(true);
    } else {
      setQuestionIndex((value) => value + 1);
      setSelected(null);
    }
  };

  const goHome = () => {
    setScreen("home");
    setShowPrompt(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const goLearning = () => {
    setScreen("learning");
    setShowPrompt(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const chooseEducation = (value: string) => {
    setSelectedEducation(value);
    setEducationMenuOpen(false);
    setEducationBranch(null);
    setSchoolBranch(null);
  };

  return localizeNode((
    <main className="app-shell">
      <header className="topbar">
        <button className="brand" onClick={goHome} aria-label="返回首页">
          <img className="brand-mark" src="/hitutor-logo.png" alt="" />
          <span>HiTutor</span>
        </button>
        <nav className="nav-links" aria-label="主导航">
          <button className={screen === "home" ? "active" : ""} onClick={goHome}>首页</button>
          <button className={screen === "learning" ? "active" : ""} onClick={goLearning}>我的学习</button>
          <button>错题本</button>
        </nav>
        <div className="header-actions">
          <label className="language-select">
            <span className="sr-only">选择语言</span>
            <select value={locale} onChange={(event) => setLocale(event.target.value as Locale)} aria-label="语言">
              <option value="zh">中文</option>
              <option value="en">English</option>
              <option value="id">Bahasa Indonesia</option>
            </select>
          </label>
          <div className="education-picker" ref={educationMenuRef}>
            <button
              className={`education-trigger ${educationMenuOpen ? "open" : ""}`}
              onClick={() => setEducationMenuOpen((open) => !open)}
              aria-haspopup="menu"
              aria-expanded={educationMenuOpen}
            >
              <span>{selectedEducation}</span><b>⌄</b>
            </button>
            {educationMenuOpen && (
              <div className="education-menu" role="menu">
                <div className="menu-branch" onMouseEnter={() => { setEducationBranch("adult"); setSchoolBranch(null); }}>
                  <button type="button" onClick={() => { setEducationBranch("adult"); setSchoolBranch(null); }}><span className="menu-icon adult">A</span>成人教育<b>›</b></button>
                  {educationBranch === "adult" && (
                    <div className="education-submenu adult-submenu">
                      <p>成人技能</p>
                      {adultEducationOptions.map((option) => (
                        <button type="button" onClick={() => chooseEducation(`成人教育 · ${option}`)} key={option}>{option}</button>
                      ))}
                    </div>
                  )}
                </div>
                <div className="menu-branch" onMouseEnter={() => setEducationBranch("student")}>
                  <button type="button" onClick={() => setEducationBranch("student")}><span className="menu-icon student">学</span>学生教育<b>›</b></button>
                  {educationBranch === "student" && (
                    <div className="education-submenu stage-submenu">
                      <p>选择学段</p>
                      {studentStages.map((stage) => (
                        <div className="stage-branch" onMouseEnter={() => setSchoolBranch(stage.name)} key={stage.name}>
                          <button type="button" onClick={() => setSchoolBranch(stage.name)}>{stage.name}<b>›</b></button>
                          {schoolBranch === stage.name && (
                            <div className="education-submenu grade-submenu">
                              <p>{stage.name}年级</p>
                              {stage.grades.map((grade) => (
                                <button type="button" onClick={() => chooseEducation(`${stage.name} · ${grade}`)} key={grade}>{grade}</button>
                              ))}
                            </div>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
          <button className="icon-button" aria-label="搜索">⌕</button>
          <button className="avatar">小知</button>
          <button className="subscribe-button" type="button"><span>✦</span> 订阅以解锁更多</button>
        </div>
      </header>

      {screen === "home" && (
        <div className="page home-page">
          <section className="hero">
            <div>
              <p className="eyebrow"><span>✦</span> 今天也要保持好奇</p>
              <h1>你好，小知同学 <span>👋</span></h1>
              <p>选择一种学习方式，开启今天的进步吧。</p>
            </div>
            <div className="streak">
              <span className="streak-icon">◒</span>
              <div><strong>7</strong><small>连续学习天数</small></div>
              <div className="streak-line"><i /><i /><i /><i /><i /><i /><i className="today" /></div>
            </div>
          </section>

          <section className="features" aria-label="学习功能">
            {featureCards.map((item) => (
              <button className={`feature-card ${item.tone}`} key={item.title}>
                <span className="feature-icon">{item.icon}</span>
                <span><strong>{item.title}</strong><small>{item.desc}</small></span>
                <b>›</b>
              </button>
            ))}
          </section>

          <TextbookBanner locale={locale} />

          <section className="course-section">
            <div className="section-heading">
              <div><span className="section-kicker">为你精选</span><h2>推荐课程</h2></div>
              <button>查看全部 <span>→</span></button>
            </div>
            <div className="course-grid">
              {courses.map((course, index) => (
                <article className="course-card clickable" key={course.title} onClick={() => openCourseCatalog(course)}>
                  <div className={`course-cover ${course.cover}`}>
                    <span className="course-tag">{course.tag}</span>
                    {index === 0 ? (
                      <div className="triangle-art"><span>{course.coverText}</span><i /></div>
                    ) : (
                      <div className="abstract-art">{course.coverText}</div>
                    )}
                    <button className="play-button" aria-label="查看课程目录">→</button>
                    <span className="duration">{course.meta}</span>
                  </div>
                  <div className="course-info">
                    <h3>{course.title}</h3>
                    <p>{course.teacher}</p>
                    <div><span>★ 4.{9 - index}</span><span>{3240 - index * 530} 人学习</span></div>
                  </div>
                </article>
              ))}
            </div>
          </section>
        </div>
      )}

      {screen === "learning" && (
        <div className="learning-page">
          <section className="learning-title">
            <div>
              <p><span>✦</span> 学习成长档案</p>
              <h1>我的学习</h1>
              <small>了解你的知识掌握情况，继续保持进步。</small>
            </div>
            <div className="last-updated">数据更新于今天</div>
          </section>

          <section className="grade-overview">
            <div className="current-grade">
              <div className="grade-orbit"><strong>A+</strong></div>
              <div><span>当前综合评分</span><h2>表现优秀</h2><p>本周完成 4 个知识点，继续保持！</p></div>
            </div>
            <div className="grade-scale">
              <div className="grade-scale-heading"><span>等级分布</span><small>根据知识掌握度综合评定</small></div>
              <div className="grade-levels">
                {gradeScale.map((grade) => <span className={grade === "A+" ? "current" : ""} key={grade}>{grade}</span>)}
              </div>
            </div>
            <div className="learning-stat"><strong>92</strong><span>综合得分</span><i><b /></i></div>
          </section>

          <div className="subject-heading"><div><span>5 个学科</span><h2>学科掌握情况</h2></div><p>知识点状态会根据你的学习和测试结果更新</p></div>

          <section className="subject-list">
            {subjects.map((subject) => (
              <article className={`subject-row ${subject.learned ? "learned" : "empty"}`} key={subject.name}>
                <div className={`subject-name ${subject.tone}`}><span>{subject.icon}</span><div><h3>{subject.name}</h3><p>{subject.learned ? "已学习 5 个知识点" : "暂无学习记录"}</p></div></div>
                {subject.learned ? (
                  <div className="knowledge-columns">
                    <div className="knowledge-group mastered">
                      <div className="knowledge-label"><span>✓</span><strong>已掌握</strong><small>{masteredMath.length} 个知识点</small></div>
                      {masteredMath.map((point) => (
                        <div className="knowledge-item" key={point}><span><i />{point}</span><button type="button">前往复习 <b>→</b></button></div>
                      ))}
                    </div>
                    <div className="knowledge-divider" />
                    <div className="knowledge-group pending">
                      <div className="knowledge-label"><span>!</span><strong>待掌握</strong><small>{learningMath.length} 个知识点</small></div>
                      {learningMath.map((point) => (
                        <div className="knowledge-item" key={point}><span><i />{point}</span><button type="button">前往复习 <b>→</b></button></div>
                      ))}
                    </div>
                  </div>
                ) : (
                  <div className="empty-subject">
                    <div className={`empty-illustration ${subject.tone}`}><i /><span>{subject.icon}</span><b /></div>
                    <div><strong>还未学习</strong><p>开始第一节课程，点亮你的知识地图。</p></div>
                    <button type="button">前往学习 <span>→</span></button>
                  </div>
                )}
              </article>
            ))}
          </section>
        </div>
      )}

      {screen === "catalog" && (
        <div className="catalog-page">
          <div className="catalog-breadcrumb"><button onClick={goHome}>首页</button><span>›</span><span>一年级课程</span><span>›</span><b>{selectedCourse.subject}</b></div>
          <section className={`catalog-hero ${selectedCourse.cover}`}>
            <div><span>HiTutor · 一年级精品课</span><h1>{selectedCourse.title}</h1><p>{selectedCourse.teacher} · 4 个知识点 · 循序渐进学习</p></div>
            <strong>{selectedCourse.coverText}</strong>
          </section>
          <div className="catalog-heading"><div><span>课程目录</span><h2>一年级{selectedCourse.subject}知识点</h2></div><p>完成当前课程后，观看广告即可继续解锁后续内容。</p></div>
          <section className="knowledge-course-list">
            {(knowledgeBySubject[selectedCourse.subject] ?? knowledgeBySubject.数学).map((knowledge, index) => (
              <article className={`knowledge-course-card ${index === 0 ? "available" : "locked"}`} onClick={index === 0 ? openLesson : undefined} key={knowledge}>
                <div className={`knowledge-cover ${selectedCourse.cover}`}><span>知识点 {index + 1}</span><strong>{index === 0 ? "▶" : "🔒"}</strong><small>{selectedCourse.subject}</small></div>
                <div className="knowledge-course-info"><span>{index === 0 ? "可免费观看" : "订阅专享"}</span><h3>知识点 {index + 1}：{knowledge}</h3><p>{selectedCourse.teacher} · {12 + index * 3} 分钟 · 配套练习</p><div><i><b style={{ width: index === 0 ? "18%" : "0%" }} /></i><small>{index === 0 ? "已学习 18%" : "尚未解锁"}</small></div></div>
                {index > 0 && <div className="course-lock-overlay"><span>🔒</span><strong>本节内容已锁定</strong><button type="button" onClick={(event) => event.stopPropagation()}>看广告解锁</button></div>}
                {index === 0 && <button className="enter-lesson" type="button">开始学习 <span>→</span></button>}
              </article>
            ))}
          </section>
        </div>
      )}

      {screen === "lesson" && (
        <div className="lesson-page">
          <div className="lesson-breadcrumb"><button onClick={goHome}>首页</button><span>›</span><button onClick={() => setScreen("catalog")}>{selectedCourse.title}</button><span>›</span><b>{(knowledgeBySubject[selectedCourse.subject] ?? knowledgeBySubject.数学)[0]}</b></div>
          <div className="lesson-layout">
            <section className="video-column">
              <div className="video-stage">
                <video
                  ref={videoRef}
                  className="lesson-video"
                  src="/videos/pythagorean-theorem.mp4"
                  controls
                  playsInline
                  preload="metadata"
                  onLoadedMetadata={(event) => {
                    const tracks = event.currentTarget.textTracks;
                    const language = locale === "zh" ? "zh-CN" : locale;
                    for (let index = 0; index < tracks.length; index += 1) {
                      tracks[index].mode = tracks[index].language === language ? "showing" : "disabled";
                    }
                  }}
                  onEnded={() => setShowPrompt(true)}
                >
                  <track
                    src="/videos/pythagorean-theorem.zh-CN.vtt"
                    kind="subtitles"
                    srcLang="zh-CN"
                    label="中文字幕"
                    default
                  />
                  <track src="/videos/pythagorean-theorem.en.vtt" kind="subtitles" srcLang="en" label="English" />
                  <track src="/videos/pythagorean-theorem.id.vtt" kind="subtitles" srcLang="id" label="Bahasa Indonesia" />
                  你的浏览器暂不支持视频播放。
                </video>
              </div>
              <div className="lesson-details">
                <div><span className="topic-pill">{selectedCourse.subject} · 一年级</span><h1>{selectedCourse.title}｜{(knowledgeBySubject[selectedCourse.subject] ?? knowledgeBySubject.数学)[0]}</h1><p>{selectedCourse.teacher} · 共 4 小节 · 已有 3,240 人学习</p></div>
                <div className="detail-actions"><button>♡ 收藏</button><button>↗ 分享</button></div>
              </div>
              <TextbookBanner compact locale={locale} />
              <div className="lesson-tabs"><button className="active">课程简介</button><button>课程目录</button><button>学习资料</button></div>
              <div className="intro-copy"><h3>本节你将学会</h3><div><span>1</span>理解勾股定理的基本概念与几何意义</div><div><span>2</span>掌握勾股定理的计算方法</div><div><span>3</span>能够运用定理解决简单的实际问题</div></div>
            </section>

            <aside className="chat-panel">
              <div className="chat-header"><div className="assistant-avatar"><img src="/hitutor-logo.png" alt="" /><span /></div><div><strong>Tutor</strong><small><i /> 随时为你答疑</small></div><button aria-label="更多">•••</button></div>
              <div className="chat-body">
                <div className="chat-tip">你可以边看视频边提问</div>
                <div className="chat-tools" aria-label="AI 学习工具">
                  <button type="button"><span>≡</span>Summarize clip</button>
                  <button type="button"><span>✦</span>Key concept</button>
                  <button type="button" className="quiz-tool" onClick={beginQuiz}><span>✓</span>Quiz</button>
                </div>
                {messages.map((message, index) => (
                  <div className={`message-row ${message.role}`} key={`${message.text}-${index}`}>
                    {message.role === "assistant" && <span className="mini-avatar"><img src="/hitutor-logo.png" alt="" /></span>}
                    <div className="bubble">{message.text}</div>
                  </div>
                ))}
                <div className="suggestions">
                  <button onClick={() => setInput("勾股定理只能用于直角三角形吗？")}>勾股定理只能用于直角三角形吗？</button>
                  <button onClick={() => setInput("可以再讲一个例题吗？")}>可以再讲一个例题吗？</button>
                </div>
                <div ref={chatEndRef} />
              </div>
              <div className="chat-input">
                <div><textarea value={input} onChange={(event) => setInput(event.target.value)} onKeyDown={(event) => { if (event.key === "Enter" && !event.shiftKey) { event.preventDefault(); sendMessage(); } }} placeholder="输入你的问题…" /><button onClick={sendMessage} disabled={!input.trim() || isSending} aria-label="发送消息">↑</button></div>
                <small>AI 回答仅供参考，请结合课程内容判断</small>
              </div>
            </aside>
          </div>
        </div>
      )}

      {screen === "quiz" && (
        <div className="quiz-page">
          <div className="quiz-header"><div><span>课后小测</span><h1>勾股定理知识检测</h1><p>通过 3 道题，看看你掌握得怎么样</p></div><button onClick={goHome}>退出测试 ×</button></div>
          <div className="quiz-progress">
            {questions.map((_, index) => <div className={index < (showResult ? 3 : questionIndex) ? "done" : index === questionIndex && !showResult ? "current" : ""} key={index}><span>{index < (showResult ? 3 : questionIndex) ? "✓" : index + 1}</span><i /></div>)}
          </div>

          {!showResult ? (
            <section className="question-card">
              <div className="question-count">第 {questionIndex + 1} 题 <span>单选题</span></div>
              <h2>{questions[questionIndex].question}</h2>
              <div className="option-list">
                {questions[questionIndex].options.map((option, index) => (
                  <button className={selected === index ? "selected" : ""} onClick={() => setSelected(index)} key={option}><span>{String.fromCharCode(65 + index)}</span>{option}<i>{selected === index ? "✓" : ""}</i></button>
                ))}
              </div>
              <div className="quiz-footer"><span>{selected === null ? "请选择一个答案" : "已选择答案，可进入下一题"}</span><button onClick={nextQuestion} disabled={selected === null}>{questionIndex === questions.length - 1 ? "提交答案" : "下一题"} <b>→</b></button></div>
            </section>
          ) : (
            <section className="result-card">
              <div className="result-badge">✓</div>
              <p>测试完成</p>
              <h2>{score === 3 ? "太棒了，全部答对！" : score >= 2 ? "掌握得不错，继续加油！" : "再复习一下，你会进步的！"}</h2>
              <div className="score-ring"><strong>{score * 100 / 3 % 1 === 0 ? score * 100 / 3 : Math.round(score * 100 / 3)}</strong><span>分</span></div>
              <div className="score-summary"><div><strong>{score}</strong><span>答对</span></div><i /><div><strong>{3 - score}</strong><span>答错</span></div><i /><div><strong>3</strong><span>总题数</span></div></div>
              <div className="result-actions"><button onClick={beginQuiz}>↻ 再测一次</button><button onClick={goHome}>返回首页 →</button></div>
            </section>
          )}
        </div>
      )}

      <div className={`floating-tutor ${floatingTutorOpen ? "open" : ""}`}>
        {floatingTutorOpen && (
          <section className="floating-tutor-dialog" aria-label="Tutor 小助手">
            <header><div><img src="/hitutor-logo.png" alt="" /><span><strong>Tutor 小助手</strong><small><i /> 在线</small></span></div><button type="button" onClick={() => setFloatingTutorOpen(false)} aria-label="关闭">×</button></header>
            <div className="floating-tutor-body"><p>你好！👋</p><div>我是 Tutor 小助手。今天想学习什么内容？我会一直在这里陪你。</div><span>当前为功能演示，暂不支持实际对话。</span></div>
            <div className="floating-tutor-input"><input type="text" placeholder="输入你的问题…" readOnly /><button type="button">↑</button></div>
          </section>
        )}
        <div className="flower-counter" aria-label="已积累 26 个小红花" title="小红花积累"><span>🌺</span><strong>× 26</strong></div>
        <button className="floating-tutor-button" type="button" onClick={() => setFloatingTutorOpen((open) => !open)} aria-label="打开 Tutor 小助手"><img src="/hitutor-logo.png" alt="" /><span /></button>
      </div>

      {showPrompt && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="quiz-prompt-title">
          <div className="quiz-modal">
            <button className="modal-close" onClick={() => setShowPrompt(false)}>×</button>
            <div className="modal-art"><span>✓</span><i>?</i><b>★</b></div>
            <span className="completed-pill">本节已学完</span>
            <h2 id="quiz-prompt-title">要来检验一下学习成果吗？</h2>
            <p>3 道精选题目，预计用时 2 分钟。<br />完成后即可查看你的掌握情况。</p>
            <button className="primary-modal-button" onClick={beginQuiz}>开始测试 <span>→</span></button>
            <button className="secondary-modal-button" onClick={() => setShowPrompt(false)}>暂时不用，继续学习</button>
          </div>
        </div>
      )}
    </main>
  ), locale);
}
