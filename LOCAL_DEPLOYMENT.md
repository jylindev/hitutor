# HiTutor 新电脑本地部署指南

本指南用于把压缩包复制到另一台电脑后，在本地启动 HiTutor Demo。无需数据库、登录系统或云端账号。

## 一、准备环境

安装 Node.js `22.13.0` 或更高版本。建议直接安装 Node.js 22 LTS。

安装完成后打开终端，确认版本：

```bash
node --version
npm --version
```

`node --version` 应显示 `v22.13.0` 或更高版本。

首次安装项目依赖需要连接互联网。依赖安装完成后，日常启动不需要重新安装。

## 二、解压项目

1. 将压缩包复制到新电脑。
2. 解压到一个路径较短、没有特殊权限限制的目录。
3. 推荐路径：

```text
D:\Projects\HiTutor
```

不要直接在压缩包内运行，也不要放在微信临时目录中。

## 三、Windows 一键启动

双击项目根目录下的：

```text
start-windows.bat
```

脚本会检查 Node.js，首次运行自动安装依赖，然后启动本地服务。

看到终端显示以下地址后，在浏览器打开：

```text
http://localhost:3000
```

请保持启动窗口开启。关闭终端窗口会停止网站。

## 四、macOS / Linux 一键启动

在项目根目录运行：

```bash
chmod +x start-unix.sh
./start-unix.sh
```

然后访问终端中显示的 Local URL，通常是 `http://localhost:3000`。

## 五、手动启动方法

如果不使用启动脚本，在项目根目录执行：

```bash
npm ci
npm run dev
```

以后再次启动只需要：

```bash
npm run dev
```

## 六、生产模式运行

如果需要以生产模式在本机运行：

```bash
npm ci
npm run build
npm run start
```

生产构建成功后再执行 `npm run start`。

## 七、停止服务

在运行服务的终端窗口按：

```text
Ctrl + C
```

## 八、常见问题

### localhost 拒绝连接

网站服务没有启动或启动窗口已关闭。重新执行 `npm run dev`，等待终端显示 Local URL。

### 3000 端口被占用

开发服务器可能自动选择其他端口。请使用终端实际显示的地址，不要固定使用 3000。

### npm ci 安装失败

确认网络连接正常，并确认 Node.js 版本不低于 22.13.0。删除不完整的 `node_modules` 后重新执行 `npm ci`。

### 视频无法播放或没有字幕

确认以下两个文件存在：

```text
public/videos/pythagorean-theorem.mp4
public/videos/pythagorean-theorem.zh-CN.vtt
```

然后按 `Ctrl + F5` 强制刷新浏览器。

### 修改后页面没有变化

确认正在正确的项目目录运行服务，并按 `Ctrl + F5` 强制刷新。开发服务运行期间，源码修改通常会自动刷新。

## 九、交给新电脑上的 Codex

在 Codex 中打开解压后的项目目录，然后发送：

```text
请先阅读 AGENTS.md、README.md、LOCAL_DEPLOYMENT.md 和 CODEX_HANDOFF.md。检查 Node.js 版本，执行 npm ci 和 npm run build。构建成功后启动本地开发服务，并告诉我浏览器访问地址。不要删除 public/videos 中的视频、字幕或 public/hitutor-logo.png，也不要在前端代码里写入 API Key。
```

## 十、关键项目文件

- `app/page.tsx`：页面内容和交互逻辑
- `app/globals.css`：全站主要样式
- `app/learning.css`：“我的学习”页面样式
- `public/hitutor-logo.png`：品牌图标与 Tutor 头像
- `public/videos/`：本地视频和中文字幕
- `package.json` / `package-lock.json`：依赖版本与启动命令
- `.openai/hosting.json`：后续使用 Codex Sites 发布时的配置

