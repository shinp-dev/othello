import type { Metadata } from "next";
import "./globals.css";

const title = "ちゃんりば | CHANRIVA — どうぶつと、リバーシ。";
const description = "どうぶつとの対局、地域のリアルイベント探し、棋譜や盤面の検討をひとつのAndroidアプリで。アカウント不要で、1台でのふたり対局にも対応。";
const home = "https://chanriva.shinp-studio.com/";
const image = new URL("images/ogp.png", home).href;

export const metadata: Metadata = {
  metadataBase: new URL(home),
  title,
  description,
  alternates: { canonical: home },
  icons: { icon: "/images/brand.png", shortcut: "/images/brand.png" },
  openGraph: {
    title, description, url: home, siteName: "ちゃんりば", locale: "ja_JP", type: "website",
    images: [{ url: image, width: 1200, height: 630, alt: "ちゃんりばのひよことうさぎ、緑のリバーシ盤" }],
  },
  twitter: { card: "summary_large_image", title, description, images: [image] },
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="ja"><body>{children}</body></html>;
}
