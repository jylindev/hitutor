# Codex 部署交接说明

## 项目目标

这是“HiTutor”前端 Demo。请在保持现有设计和交互的前提下，帮助用户在新机器上启动或部署。

## 接手后的标准流程

1. 阅读 `README.md`、`LOCAL_DEPLOYMENT.md`、`app/page.tsx`、`app/globals.css`、`app/learning.css`、`.openai/hosting.json`。
2. 检查 Node.js 版本，必须为 `22.13.0` 或更高版本。
3. 在项目根目录执行 `npm ci`。
4. 执行 `npm run build`，修复真实的构建错误。
5. 本地预览时执行 `npm run dev`，使用终端显示的 Local URL。
6. 用户要求发布时，使用 Codex 的 `sites-building` 与 `sites-hosting` 工作流部署；不要擅自改用不兼容的项目脚手架。

## 部署事实

- 框架：React 19 + Next.js 兼容 API + vinext + Vite
- 默认端口：`3000`
- 持久化：无
- 登录：无
- D1：无
- R2：无
- 外部 API：尚未接入
- 媒体：本地 MP4 与 WebVTT 字幕，均位于 `public/videos/`
- 构建命令：`npm run build`
- 本地开发命令：`npm run dev`
- 生产启动命令：`npm run start`

## 验收清单

- 首页可以正常加载。
- 顶部显示 HiTutor 品牌图标和名称。
- “我的学习”页面显示 A+—F 评分、五个学科及知识点状态。
- 只有第一张课程卡可以进入播放页。
- 视频可以播放，中文字幕默认显示。
- 视频播放结束后出现测试弹窗。
- 聊天框中的 `Quiz` 可以直接进入答题页。
- 聊天助教名称为 Tutor，头像与首页品牌图标一致。
- `Summarize clip` 和 `Key concept` 有点击视觉反馈，但不执行事件。
- 三道题可以逐题作答，完成后显示分数。
- 教育分类菜单支持成人技能，以及小学、初中、高中、大学的年级级联选择。

## DeepSeek 后续接入

聊天区目前仅为前端演示。若用户要求接入 DeepSeek：

1. 新增服务端 API 路由作为代理。
2. 通过环境变量读取 API Key，绝不能在 `app/page.tsx` 或浏览器请求中暴露密钥。
3. 为请求增加加载、失败、超时和取消状态。
4. 保留当前模拟回答作为无密钥时的开发降级方案，除非用户要求移除。

## 可直接发给新机器 Codex 的提示词

```text
请接手这个“HiTutor”前端 Demo。先完整阅读 README.md、LOCAL_DEPLOYMENT.md 和 CODEX_HANDOFF.md，安装依赖并运行 npm run build。若构建成功，请启动本地预览并告诉我访问地址；若我要求上线，请使用项目已有的 .openai/hosting.json 和 Codex Sites 工作流部署。保留品牌图标、“我的学习”页面、本地视频、中文字幕、教育分类菜单、Tutor 聊天快捷按钮和三题测试的现有行为。不要在前端写入任何 API Key。
```
