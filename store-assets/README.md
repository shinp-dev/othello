# ちゃんりばのストア素材

日本語の[掲載文案](listing-ja.md)と、アカウント不要版の画像です。公開や審査提出は行っていません。

| 用途 | ファイル | サイズ |
| --- | --- | --- |
| Google Play アイコン | [app-icon-512x512.png](upload-ready/app-icon-512x512.png) | 512 × 512 RGBA、角丸なし |
| Google Play フィーチャーグラフィック | [feature-graphic-1024x500.png](upload-ready/feature-graphic-1024x500.png) | 1024 × 500 RGB |
| SNS・動画サムネイル | [social-thumbnail-1280x720.png](social-thumbnail-1280x720.png) | 1280 × 720 RGB |
| 公式サイトの共有画像 | [ogp.png](../landing-page/public/images/ogp.png) | 1200 × 630 RGB |
| 公式サイトのメイン画像 | [forest-game.webp](../landing-page/public/images/forest-game.webp) | 680 × 540 透過 WebP |

## 公開前に残っている作業

- [日本語の画面5点](screenshots/README.md)はアプリの Compose 画面を自動描画した候補。提出前に署名済みの配布候補を実機で開き、掲載画面と照合する。旧版の画像は機能や配色が異なるため掲載セットから除外した。上記の盤面と動物は紹介用のビジュアルで、アプリのスクリーンショットとしては使わない。
- 盤面画像の読み取り・補正、通信を切ったときの動作などを配布候補ビルドで確認し、掲載文やプライバシーポリシー、Play Console の回答と照合する。
- [公開準備資料](../docs/release.md)と署名を確認する。[旧ビルドの記録](release-manifest.md)は証明書不一致の記録で、提出用ファイルではない。署名済みAABと鍵はGitに追加しない。

## 素材の出所と再生成

ひよことうさぎは旧アプリの `drawable-nodpi/animal_companion_*.webp` を [source](source/) に移して使用。盤面は通常の初期配置から14手進めた局面で、盤と石をCSSで描画した。LPの顔写真4枚は旧アプリの `animal_gallery_*_1.webp` の複製。

通常のアプリ・Webビルドは生成済み画像を利用する。ビジュアルを変更するときだけ、Node.js、Playwright（Chromium）、Sharp、Noto Sans CJK JP を用意してリポジトリ直下から `node store-assets/render.cjs` を実行する。既存のChromiumを利用する場合は `CHROME_PATH` を指定できる。生成後は書体と画像の見切れを確認する。

### 双葉のアイコン

白黒の石と双葉の[透過原画](source/sprout.png)は、このアプリ向けに画像生成で作成したもの。背景色は Android の `ic_launcher_background` を共通で使う。リポジトリ直下で `node store-assets/render.cjs --icons-only` を実行すると、Sharp で Android の前景、Google Play 用、LP 用をまとめて再生成できる。Android は最小 API 26 のため、通常と丸型で同じ[アダプティブアイコン](../app/src/main/res/mipmap-anydpi/ic_launcher.xml)を使う。テーマ適用時の[単色版](../app/src/main/res/drawable/ic_launcher_monochrome.xml)はベクターで白石を輪郭、黒石を塗りで表す。原画の形を変える場合は単色版も確認する。LP の app-icon.png と Play の 512 px 画像は同一で、ヘッダーとファビコンは 128 px の brand.png を使う。

公開前に丸型の表示で双葉が切れないこと、通常の起動アイコンとストア画像が同じ意匠であることを確認する。対局相手としてのひよこやうさぎは紹介画像に残す。
