# ちゃんりばの Supabase 検証環境と本番の確認

[現行アプリのビルドと起動](../../README.md#開発環境と確認コマンド)には Supabase の設定もログインも不要。旧アカウントの削除と、削除時に研究参加履歴からアカウントとの対応を外す処理を維持する。Research の収集と定期集計は停止済み。[外部サービスの管理](../operations.md#外部サービスの管理)に停止済みの機能と運用先をまとめている。

## ローカルでの回帰テスト

Docker が動作する検証環境で、リポジトリ直下から [CI](../../.github/workflows/ci.yml) と同じ Supabase CLI の版を使う。ローカルの新規環境であれば、本番へのリンクや認証情報は不要。

```sh
pwsh -NoProfile -File scripts/check-sql-security.ps1
supabase start
supabase test db
supabase stop
```

[テスト](../../supabase/tests/)では旧対戦のデータ構造とクライアントのアクセス拒否も確認する。旧アプリでのログイン、対戦成立、レート更新は確認項目から外した。Android の `local.properties` に Supabase の接続値を追加しない。

## 新しい検証用プロジェクトが必要な場合

メールや Web からの削除依頼を検証するときだけ、本番から分離したテスト用の環境を使う。

1. 東京リージョンの Free プランを使用し、カード登録や有料化が必要なら中止する。データ API は有効、新規テーブルの自動公開は無効、自動 RLS は有効とする。接続先が検証用であることを照合する。
2. 空の検証用 DB に [マイグレーション一式](../../supabase/migrations/) をファイル名順に適用する。028 は欠番。2027年1月の[対戦停止](../../supabase/migrations/20270101014232_retire_online_play.sql)と[補助関数の権限整理](../../supabase/migrations/20270101015841_retire_legacy_match_helper_grants.sql)、[Research の参加・閲覧停止](../../supabase/migrations/20270101232856_retire_research_enrollment_and_viewing.sql)も含める。既存環境では適用履歴と差分を確認し、適用済みの SQL を再実行しない。日次レートのジョブは作成しない。
3. メール認証と確認メールを有効にし、[Web 側の経路](../../landing-page/README.md#公開ルート)に合わせて検証用サイトの `/account-deletion/confirm` と `/reset-password` を許可する。検証用サイト、管理用 Worker、Auth と DB がすべて同じ検証環境を参照することを確認する。鍵は各環境のシークレットストアで管理する。
4. 検証専用アカウントで削除受付から完了までを確認する。パスワード経由とメールリンク経由を区別し、[Research との対応解除](../03_研究データ/研究データ運用.md#アカウント削除の確認)も確認する。新規環境の Research 収集許可は初期値のままにする。本番のユーザーや棋譜を検証用にコピーしない。

## 本番の確認

Supabase の対象が `othello` であることを[プロジェクト参照](../03_研究データ/研究データ運用.md#本番プロジェクト)と照合する。以下は読み取りのみ。確認のためにジョブや削除処理を手動実行しない。

1. SQL Editor で [verify-hosted-supabase.sql](../../scripts/verify-hosted-supabase.sql) を実行する。`hosted_contract` の全項目が `true` であることを確認する。特に以下を照合する。

   | 項目 | 期待する状態 |
   | --- | --- |
   | `online_client_functions_closed`・`online_tables_closed` | 旧対戦の関数とテーブルへのクライアントアクセスが閉じている |
   | `online_realtime_closed`・`legacy_signal_sequence_closed` | 旧対戦通知の配信とシグナリング用シーケンスの利用が停止している |
   | `account_deletion_available` | 旧利用者の削除依頼、管理用の期限判定・準備・研究履歴との対応解除・完了の権限が残っている |
   | `research_status_rpc`・`research_withdrawal_only`・`research_position_closed` | 本人の同意確認・撤回を維持し、新規参加と統計閲覧を停止している |
   | `research_batch_role_limited`・`research_private_acl` | Research バッチの権限が限定され、非公開データが保護されている |

2. `active_research_policies` と `research_collection_enabled` は独立した確認欄。2027年1月2日の停止後は、それぞれ `1` と `false` が正常。`hosted_contract` がすべて `true` でも別に照合する。[Research の停止確認](../03_研究データ/研究データ運用.md)を参照。
3. Supabase Cron で次の結果が1行、`active = false` であることを確認する。ジョブが見つからない場合は対象プロジェクトと履歴を照合する。

   ```sql
   select jobname, active
   from cron.job
   where jobname = 'daily-rating-snapshot';
   ```

4. アカウント削除の定期処理は Cloudflare の `othello-admin` が担当する。10分間隔の Cron と Supabase のログで `queue_expired_account_deletions` と `account_deletion_requests` の応答を確認する。正常応答だけでは個別の削除完了は判定できない。調査記録に個人情報やトークンを含めない。
5. 手順1の結果で次の2列を確認する。

   - `deletion_blocking_reservations` はオンライン終了後は 0 が正常。旧対戦の予約は期限切れでも[本人からの受付](../../supabase/migrations/202608110021_research_account_unlink.sql)と[管理側の削除準備](../../supabase/migrations/202608150026_remove_retired_profile_verification.sql)を妨げる。残っている場合は[旧対戦の結果待ち](https://github.com/shinp-dev/othello/issues/10)と期限を調べる。予約の直接削除や全対戦の一括処理は避け、個別の対応は承認を得る。
   - `outstanding_deletion_requests` は受付済みで未完了の件数。受付直後は次の定期処理を待つ。0 件でも、予約で受付前に止まった利用者は含まれない。

[旧版の環境構築記録](https://github.com/shinp-dev/othello/blob/0b5cefde5020bb199b3e6b2473bd9b1d44a3940d/docs/06_基盤・外部サービス/Supabase検証環境構築.md) は過去の問い合わせ調査用。旧対戦の復旧や本番 DB の再構築には使わない。
