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
- `/account-deletion`: 旧版で登録したユーザー向けのWebアカウント削除受付
- `/account-deletion/confirm`: Supabase Authの確認リンクからWeb削除リクエストを開始するページ
- `/signup-complete`: Supabase Authのメール確認完了案内
- `/reset-password`: Supabase Authの再設定リンクから新しいパスワードを設定するページ
- `/api/account-deletion/start`: 同一originの削除受付API。既存Supabase Email/Password Authで本人確認し、旧版のAndroidアプリと同じ`request_account_deletion()` RPCを呼ぶ
- `/api/account-deletion/email/start`: パスワードを使えないユーザーへSupabase Authの確認リンクを送るAPI。新規アカウントは作らない
- `/api/account-deletion/email/confirm`: 確認リンクのaccess tokenで旧版のAndroidアプリと同じ`request_account_deletion()` RPCを呼ぶAPI
- `/api/password-reset/complete`: 再設定リンクのaccess tokenでSupabase Authのパスワードを更新する同一origin API
- `/api/app-config`: 旧版のAndroid起動ゲート向けの公開read-only設定API。`android_min_version_code`を返し、Supabaseへ問い合わせない

Web削除APIはservice-role keyを持ちません。パスワードやaccess tokenを保存・ログ出力せず、実削除は`cloudflare-admin`の信頼済みWorkerが行います。`SUPABASE_ANON_KEY`はCloudflare runtime設定から渡し、tracked fileへ値を記録しません。

パスワード再設定はSupabase Auth標準のメールリカバリを使用します。旧パスワードは表示・保存・復元せず、再設定完了時だけ新しいパスワードをAuthへ送信します。Supabase DashboardのAuth URL Configurationには、`https://chanriva.shinp-studio.com/reset-password`と`https://chanriva.shinp-studio.com/account-deletion/confirm`をRedirect URLとして登録してください。後者はメールリンク削除受付用です。[公式サイトの Worker](worker/index.ts) が Supabase Auth の `/auth/v1/otp` に送る `redirect_to` は URL のクエリに固定し、JSON 本文にはメールアドレスと `create_user: false` を渡します。利用者が戻り先を指定することはできません。

アカウントライフサイクルは、未確認登録を7日、確認済みで最終利用から365日経過したアカウントを削除処理の対象にします。どちらも`cloudflare-admin`の既存削除パイプラインへキューし、Web Workerから直接Authや個人データを削除しません。

`/account-deletion/confirm`のメールリンク受付と、未確認登録・休眠アカウントの自動削除は、リポジトリ上の実装とmigrationが正本です。`202608180027_account_lifecycle.sql`は本番適用済みです。2027年1月1日に [管理用 Worker の10分間隔の Cron と定期確認の応答](../docs/operations.md#オンライン対戦の停止記録) を確認しました。[本番の確認手順](../docs/06_基盤・外部サービス/Supabase検証環境構築.md#本番の確認)で旧対戦の予約と未完了の削除依頼を確認します。

メール送信の受付表示だけでは、登録の有無や到達は分かりません。Supabase の許可 URL とメールテンプレートを照合し、メール内のリンクから `/account-deletion/confirm` に戻れることを確認します。本番の戻り先設定とメール到達から実削除までの動作は未確認です。削除テストは検証環境の専用アカウントで、メールリンクとパスワードを別々に試します。

## 開発・検証

必要環境はNode.js `>=22.13.0`です。

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run build
```

`npm test`はproduction build後、LP、Privacy Policy、Web account deletion、signup completion、same-origin/fail-closed API境界を確認します。

## Cloudflare設定

- Worker name: `chanriva`
- production domain: `chanriva.shinp-studio.com`
- tracked config: `wrangler.toml`
- 旧版の最低対応コードは [wrangler.toml](wrangler.toml) の `ANDROID_MIN_VERSION_CODE` で管理します。2027年1月1日に [本番 API](https://chanriva.shinp-studio.com/api/app-config) の応答で `android_min_version_code` が 7 であることを確認しました。[旧版の問い合わせ対応](../docs/operations.md#旧版の問い合わせ対応)を参照してください。
- required runtime value: `SUPABASE_ANON_KEY`
- `SUPABASE_SERVICE_ROLE_KEY`はこのWorkerへ設定しない

Cloudflare Workers BuildsはGitHub repository `shinp-dev/othello`と連携しています。production branchは`main`、root directoryは`landing-page`、production deploy commandは`npx wrangler deploy`です。`main`へのpushは、このディレクトリに差分がなくても監視path設定により本番Web deployを起動し得ます。main pushとCloudflare設定変更はOWNER承認対象です。

手動deploy、別Worker/siteの作成、route変更は通常のbuild/testに含めません。
