import type { Metadata } from "next";
import "./globals.css";
import "./learning.css";
import "./commercial.css";

export const metadata: Metadata = {
  title: "HiTutor · 智能学习空间",
  description: "视频学习、AI 答疑与课后测试一站式学习体验。",
  icons: {
    icon: "/hitutor-logo.png",
    shortcut: "/hitutor-logo.png",
  },
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="zh-CN">
      <body>{children}</body>
    </html>
  );
}
