# ちゃんりばの運用

通常の更新は [対戦相手](opponent-packs.md) とリアルイベントの2種類。アプリ、LP、ストアの紹介人数やイベント件数を毎回書き換える必要はない。配信元リポジトリの main 更新は公開操作として扱う。

アプリはプロセスの起動時に対戦相手とイベントの配信を確認する。標準評価データは有効な保存分がないときだけ取得する。「更新してください」と出たら「更新」で失敗分を再試行する。各メニューの開き直しで配信元への再照会は行わない。

## 人と楽しむ ― リアルイベント

1. [chanriva-events](https://github.com/shinp-dev/chanriva-events) の作業ブランチで [events.json](https://github.com/shinp-dev/chanriva-events/blob/main/events.json) に主催者の案内を確認した大会・体験会を追加する。詳細画面から主催者の外部サイトへ移動する。アプリ内に申込者情報は持たない。連盟の地域別情報は別リンクがあるので重複掲載しない。
2. 次の例の各値を実際の情報で置き換える。末尾の2項目は任意。既存の7項目だけなら開催日当日まで表示する。

```json
[
  {
    "prefectureCode": "13",
    "prefectureName": "東京都",
    "date": "2027-02-20",
    "eventName": "体験会（記入例）",
    "venueName": "会場名",
    "sourceUrl": "https://example.com/events",
    "retrievedDate": "2027-01-20",
    "endDate": "2027-02-21",
    "displayUntil": "2027-02-18"
  }
]
```

3. `date` は初日、`endDate` は最終日、`retrievedDate` は主催者の案内を最後に確認した日。すべて日本時間の年月日。表示は掲載時から `endDate` と `displayUntil` の早い方の当日まで。例では2月18日まで表示され、19日から自動で隠れる。旧版にも伝わるよう、申込締切は主催者ページにも記載があることを確認する。
4. `python -m json.tool events.json` で構文を確認し、都道府県コードが文字列の `01`〜`47`、日付順が妥当、リンクが主催者サイトに開くことを点検する。全体は500件・256 KiB 以内。承認後、検証端末でアプリのプロセスを再起動し、[配信 JSON](https://raw.githubusercontent.com/shinp-dev/chanriva-events/main/events.json) とアプリの一覧・詳細・外部リンクを照合する。

[イベント画面](../app/src/main/kotlin/com/example/othello/events/RealEventScreen.kt) は開催日、都道府県コード、イベント名の順に並べる。最初の4件を表示し、5件以上なら全件表示に切り替えられる。壊れた項目は除外し、取得失敗・全件不正時は保存済みの有効な情報を使う。キャッシュは OS が消去する場合があり、外部リンクには通信が必要。空配列 `[]` は正しい「掲載なし」としてキャッシュも空になる。掲載停止や訂正は端末が再取得するまで反映されない。期限は画面復帰時と日本時間の深夜0時にも確認する。

不具合時は `adb logcat -s ChanrivaEvents` を見る。`INVALID_FEED` は書式・件数、`FETCH_FAILED` は通信と配信先、`CACHE_READ_FAILED` と `CACHE_WRITE_FAILED` は端末の保存状態を確認する。直すときは最後に正常だった JSON を基に、終了済み・中止済みの情報を再掲載しないよう差分を確認する。

## 0.3.0 公開後の外部サービス

2027年1月1日に製品版 0.3.0 の公開と [起動設定](https://chanriva.shinp-studio.com/api/app-config) の最低対応コード 7 を確認した。旧版が更新を求めた場合は Google Play から上書き更新する。**サービス停止・本番設定変更・データ削除には事前承認が必要**。

| 対象 | 維持する理由・縮小の判断 |
| --- | --- |
| GitHub、Edax 配布元 | 配信ファイルと初回の評価データ取得に必要。公開パスを維持し、配信失敗時は URL とリリース添付ファイルを確認する。 |
| [LP Worker](../landing-page/README.md) と独自ドメイン | 法務ページ、設定案内、「深く楽しむ → その他 → 旧アカウントの削除手続き」からの [削除受付](https://chanriva.shinp-studio.com/account-deletion)、旧版の起動設定に必要。main 更新時の自動デプロイ設定にも注意。 |
| Supabase Auth・DB、[管理 Worker](../cloudflare-admin/src/index.ts) | 既存アカウントの本人確認と削除依頼の処理を維持。[10分間隔の設定](../cloudflare-admin/wrangler.toml) でアカウントの期限判定と削除依頼だけを処理する。 |
| [オンライン対局 Worker と Durable Objects](../cloudflare-people-play/wrangler.jsonc) | 対局・観戦・交流は提供終了。既存の保存領域を維持するためクラス名と移行履歴を残す。新規作成は不要。Cloudflare で専用 Worker の公開経路、プレビュー URL、稼働中の接続が残っていないかを確認する。他の Worker は停止しない。 |
| Research の同意・収集・集計と [定期処理](../.github/workflows/research-batch.yml) | サーバー機能とデータを維持。端末の検討・変化保存に同意照会はない。設定上は毎時17分・47分に処理。待ち件数と実行時間を調べ、負荷が小さい場合のみ間隔の延長を検討する。処理の遅延と引き換えになる。 |

[対局の停止処理](../supabase/migrations/20270101014232_retire_online_play.sql) は旧アプリからのアクセスと対戦通知を閉じ、棋譜やアカウントは保持する。Supabase Cron の `daily-rating-snapshot` は無効化済み。[本番の確認用 SQL](../scripts/verify-hosted-supabase.sql) でアクセスと通知の停止を確認する。Research の収集許可は別欄で確認する。停止時の有効ポリシーは1件で収集許可は有効のまま。これはアプリからの新規参加や集合統計の閲覧を有効にする設定ではない。

請求確認時は Supabase のプラン・容量・転送量、Cloudflare のリクエスト・CPU・Durable Objects の時間とストレージ、Actions の実行時間、ドメイン更新料を照合する。処理停止だけで固定費が下がるとは限らない。稼働の有無は管理画面の利用実績・ジョブ履歴から確認する。

### 日常管理を増やさないために

- 期限・請求・ジョブ失敗・脆弱性の通知先とドメイン更新を確認しておく。障害時は旧版の削除依頼が滞留していないかも調べる。削除の動作確認は検証環境のテストアカウントで行う。
- LP には管理用の鍵を置かない。管理 Worker と Research の認証情報は各実行環境で管理し、失効や担当変更時に見直す。個人情報・トークン・棋譜を障害報告に添付しない。
- 版を更新するときは、同じ端末に残っている旧攻略済み情報が端末単位にまとまる点を確認する。旧設定値は維持する。棋譜・検討データは端末内にあり、再インストールやデータ消去では失われ得る。上書き更新で検証する。
