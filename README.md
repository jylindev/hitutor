# HiTutor 前端 Demo

一个面向学习场景的交互式前端演示，包含功能入口、视频学习与 AI 聊天占位、视频结束提示和三道勾股定理测试题。

## 已实现功能

- 首页功能入口和推荐课程列表（仅第一条视频课程可进入）
- 成人教育 / 学生教育三级分类菜单
- “我的学习”评分页与五科知识掌握状态
- 本地 MP4 视频播放和默认中文字幕
- 视频播放结束后自动弹出测试提示
- AI 聊天框演示（尚未接入 DeepSeek API）
- `Summarize clip`、`Key concept` 静态按钮
- `Quiz` 按钮直接进入三道选择题
- 逐题作答和最终分数展示
- 桌面端与移动端响应式布局

## 环境要求

- Node.js `>= 22.13.0`
- npm（Node.js 安装包自带）

## 解压后启动

Windows 用户可双击：

```text
start-windows.bat
```

macOS / Linux 用户可在终端执行：

```bash
chmod +x start-unix.sh
./start-unix.sh
```

启动脚本会在首次运行时自动执行 `npm ci`。也可以手动启动：

在项目根目录打开终端：

```bash
npm ci
npm run dev
```

浏览器访问：

```text
http://localhost:3000
```

如果 3000 端口被占用，终端会显示实际使用的本地地址，以终端输出为准。

## 生产构建

```bash
npm run build
npm run start
```

## 主要文件

- `app/page.tsx`：全部页面内容和交互
- `app/globals.css`：页面视觉样式和响应式布局
- `app/learning.css`：“我的学习”页面样式
- `public/hitutor-logo.png`：HiTutor 品牌与 Tutor 头像
- `public/videos/pythagorean-theorem.mp4`：课程视频
- `public/videos/pythagorean-theorem.zh-CN.vtt`：中文字幕
- `.openai/hosting.json`：Codex Sites 部署配置
- `CODEX_HANDOFF.md`：交给另一台机器上的 Codex 时使用的说明
- `LOCAL_DEPLOYMENT.md`：新电脑本地部署的完整步骤和故障排查
- `start-windows.bat` / `start-unix.sh`：首次安装依赖并启动本地服务

## 注意事项

- 当前聊天回答是前端模拟内容，没有发送网络请求。
- 接入 DeepSeek 时不要把 API Key 写入前端代码或提交到源码中，应通过服务端接口和环境变量保存。
- 视频和字幕必须保留在 `public/videos/`，否则播放页会缺少媒体资源。
- `node_modules`、构建产物和本机日志不在交接压缩包内；首次使用必须执行一次 `npm ci`。
