# ちゃんりば公式サイト

`landing-page/`は、ちゃんりば / CHANRIVAの公式LPとGoogle Play向け法務・アカウント導線の正本です。Cloudflare Worker `chanriva`として`https://chanriva.shinp-studio.com`へ配信します。

アカウント不要版では、どうぶつ対局、リアルイベント、棋譜の検討を紹介します。トップには実機画面と混同しない紹介用の動物・盤面画像を使っています。紹介欄の3枚はアプリの画面を日本語で自動描画したものです。[素材の再生成と画面の確認手順](../store-assets/README.md)も参照してください。公開前に配布対象ビルド、Webの説明、現行版と旧版のデータの扱い、プライバシーポリシーの確認日を照合してください。

## 掲載内容を更新するタイミング

対戦相手は代表例だけを掲載し、開催日時やイベント一覧はアプリで案内します。LPは配信データを取得しません。対戦相手やイベントを追加するたびにLPを公開し直す必要はありません。

掲載した動物の提供を終了するときや、画面・操作手順を変えるときは、紹介文と[ストア・LPの掲載画像](../store-assets/screenshots/README.md)を一緒に確認します。初回準備や評価データの扱いを変えるときは、トップと `/edax` の案内も確認します。

## 公開ルート

- `/`: 製品LP
- `/edax`: 対局・検討用の評価データの設定案内
- `/privacy`: 現行版と旧版のプライバシーポリシー
- `/account-deletion` はストアと配信済みアプリが参照する削除完了案内です。URLと問い合わせ先を維持します。
- `/account-deletion/confirm`、`/signup-complete`、`/reset-password` は古いメールのパラメータを引き継がず完了案内へ移動します。
- 旧削除・パスワード再設定 API は HTTP 410 を返します。入力内容は読み取らず、認証やメール送信を行いません。
- `/api/app-config` は旧版用に `android_min_version_code` を返します。アカウント廃止後も残します。

公式サイトはSupabaseに接続しません。アカウント整理と管理用Workerの扱いは[運用記録](../docs/operations.md#旧アカウントの整理)を参照してください。

## 開発・検証

必要環境はNode.js `>=22.13.0`です。

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run build
```

`npm test`はproduction build後、LP、プライバシーポリシー、削除完了案内、旧リンクの転送、旧APIの停止、最低対応コードを確認します。

## Cloudflare設定

- Worker name: `chanriva`
- production domain: `chanriva.shinp-studio.com`
- tracked config: `wrangler.toml`
- 旧版の最低対応コードは [wrangler.toml](wrangler.toml) の `ANDROID_MIN_VERSION_CODE` で管理します。2027年1月1日に [本番 API](https://chanriva.shinp-studio.com/api/app-config) の応答で `android_min_version_code` が 7 であることを確認しました。[旧版の問い合わせ対応](../docs/operations.md#旧版の問い合わせ対応)を参照してください。
- Supabaseの接続設定やキーは不要です。管理用Workerの鍵を公式サイトに設定しないでください。

Cloudflare Workers BuildsはGitHub repository `shinp-dev/othello`と連携しています。production branchは`main`、root directoryは`landing-page`、production deploy commandは`npx wrangler deploy`です。`main`へのpushは、このディレクトリに差分がなくても監視path設定により本番Web deployを起動し得ます。main pushとCloudflare設定変更はOWNER承認対象です。

手動deploy、別Worker/siteの作成、route変更は通常のbuild/testに含めません。
