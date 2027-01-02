# ちゃんりばの Supabase 検証環境と本番の確認

[現行アプリのビルドと起動](../../README.md#開発環境と確認コマンド)には Supabase の設定もログインも不要。[旧アカウントの整理](../operations.md#旧アカウントの整理)は完了し、公式サイトも Supabase から独立した。Research の収集と定期集計は停止済み。[外部サービスの管理](../operations.md#外部サービスの管理)に停止済みの機能と運用先をまとめている。

## ローカルでの回帰テスト

Docker が動作する検証環境で、リポジトリ直下から [CI](../../.github/workflows/ci.yml) と同じ Supabase CLI の版を使う。ローカルの新規環境であれば、本番へのリンクや認証情報は不要。

```sh
pwsh -NoProfile -File scripts/check-sql-security.ps1
supabase start
supabase test db
supabase stop
```

[テスト](../../supabase/tests/)では旧対戦のデータ構造とクライアントのアクセス拒否も確認する。旧アプリでのログイン、対戦成立、レート更新は確認項目から外した。Android の `local.properties` に Supabase の接続値を追加しない。

現行の公式サイトは[認証を使わずにテスト](../../landing-page/README.md#開発・検証)できる。メール認証や旧リンクの許可設定は不要。本番のユーザーや棋譜を検証用にコピーしない。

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

4. [Authと研究参加の紐付け](../03_研究データ/研究データ運用.md#アカウント削除の確認)が残っていないことを確認する。管理用 Worker は停止準備中。停止後の確認のために Cron を再開しない。調査記録に個人情報やトークンを含めない。
5. 手順1の結果で次の2列を確認する。

   - `deletion_blocking_reservations` はオンライン終了後は 0 が正常。旧対戦の予約は期限切れでも[本人からの受付](../../supabase/migrations/202608110021_research_account_unlink.sql)と[管理側の削除準備](../../supabase/migrations/202608150026_remove_retired_profile_verification.sql)を妨げる。残っている場合は[旧対戦の結果待ち](https://github.com/shinp-dev/othello/issues/10)と期限を調べる。予約の直接削除や全対戦の一括処理は避け、個別の対応は承認を得る。
   - `outstanding_deletion_requests` は受付済みで未完了の件数。整理完了後は0が正常。増えた場合は新規登録の有無と要求元を確認する。

[旧版の環境構築記録](https://github.com/shinp-dev/othello/blob/0b5cefde5020bb199b3e6b2473bd9b1d44a3940d/docs/06_基盤・外部サービス/Supabase検証環境構築.md) は過去の問い合わせ調査用。旧対戦の復旧や本番 DB の再構築には使わない。
