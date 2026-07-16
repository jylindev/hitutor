# HiTutor Android App

`feature/app` 是 HiTutor 的原生 Android 版本，使用 Java 与 Android SDK 标准组件实现，不依赖 WebView。网页版本保留在 `main` 分支。

## 功能

- 中文、English、Bahasa Indonesia 三语切换
- 首页、学习档案、视频课程、Tutor 演示、三题测验
- 错题自动保存到本机 `SharedPreferences`
- 本地 MP4 视频播放
- 根据当前界面语言自动加载中文、英文或印尼语字幕
- 小猴子 Tutor 品牌形象

## 环境要求

- JDK 17
- Android SDK 34
- Android Build Tools 35 或更高

## 构建

```bash
./gradlew assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

安装到已连接设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
