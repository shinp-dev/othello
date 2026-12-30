# 日本語の掲載候補

アプリの Compose 画面を Robolectric（API 36、日本語、360 × 760 dp、1080 × 2280 px）で描画した画像。03 と 04 はアプリのコミット `fc7f64ad`、01・02・05 は `e44ac016`。端末のシステムバーは含まない。テスト用の対局で撮影し、個人の棋譜や個人情報は使っていない。

| 画像 | 内容 |
| --- | --- |
| 01-photobook.png | 対戦相手のフォトブック |
| 02-rabbit.png | うさぎのページ |
| 03-human.png | ふたりで対局の12手目終了時。手番の右に「待った」、下段に「投了」「新しい対局」 |
| 04-review.png | うさぎ戦の投了後、最後に自分が打つ直前の局面で候補手を自動評価 |
| 05-home.png | ホームの3つの入口 |

LPでは 01・03・04 を長辺1140 pxの WebP に変換して使用。開催期限のあるイベントの画像は掲載素材から外し、イベント紹介は文章で残した。ストア提出前に配布対象のビルドと端末上で照合する。画面に差があれば該当画像を撮り直す。公開用に選定した画像だけを upload-ready に追加する。

LPとストアの画面をそろえるには、このディレクトリの PNG を更新し、リポジトリ直下から ImageMagick で変換する。更新した番号だけを指定してもよい。LPの代替テキストとキャプションも画面と照合する。

```sh
for shot in 01-photobook 03-human 04-review; do
  magick "store-assets/screenshots/$shot.png" -resize 540x1140 -quality 90 \
    "landing-page/public/images/${shot#*-}.webp"
done
```
