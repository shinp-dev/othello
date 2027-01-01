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

## 外部サービスの管理

**2027年1月1日（日本時間）にオンライン対戦・観戦・交流・レートの提供を終了した。** 端末1台の「ふたりで対局」と動物対戦は引き続き利用できる。日常の更新は対戦相手とリアルイベントの2種類。

| 対象 | 状態 | 保守時の確認先 |
| --- | --- | --- |
| GitHub の配信元・Edax | 維持 | パックとイベントの配信 URL、標準評価データの取得先を維持する。 |
| [公式サイト `chanriva`](../landing-page/README.md) | 維持 | 公式ドメイン、プライバシー、[旧アカウントの削除受付](https://chanriva.shinp-studio.com/account-deletion)、メールの戻り先、[旧版の起動設定](https://chanriva.shinp-studio.com/api/app-config) を維持する。main 更新で自動デプロイされ得る。 |
| [管理用 `othello-admin`](../cloudflare-admin/src/index.ts)・Supabase Auth / DB | 維持 | [10分ごとの Cron](../cloudflare-admin/wrangler.toml) で旧アカウントの期限判定と削除依頼を処理する。対戦終了後も止めない。 |
| [対戦専用 `chanriva-people-play`](../cloudflare-people-play/wrangler.jsonc) | 恒久停止 | 本番 URL・プレビュー URL ともにオフ。ルートなしが正常。Worker と Durable Objects の保存領域は残し、通常のリリースでは再デプロイしない。 |
| Supabase の対戦機能・日次レート集計 | 恒久停止 | 旧クライアントのアクセスと対戦通知を停止。`daily-rating-snapshot` は無効のまま維持する。 |
| [Research](03_研究データ/README.md) | 収集・定期集計を停止 | 収集許可は無効、[GitHub Actions](../.github/workflows/research-batch.yml) は手動実行のみ。通常の運用では実行不要。旧アカウント削除時の対応解除は維持する。 |

### 旧版の問い合わせ対応

- Google Play で製品版 **0.3.0（versionCode 7）** の100%公開を確認し、[PR #138](https://github.com/shinp-dev/othello/pull/138) で最低対応コードを7に変更した。更新判定が働く旧版では、端末内の棋譜や対局を開くにも Google Play からの上書き更新が必要。端末のデータを守るため、再インストールやストレージ消去を案内しない。
- 旧サーバーからの棋譜の新規取得は終了した。端末に保存済みの棋譜と変化は[端末内データの扱い](README.md#引継ぎ時に変えない値)を参照。旧アカウントの削除は「深く楽しむ → その他 → 旧アカウントの削除手続き」から案内する。

### オンライン対戦の停止記録

2027年1月1日（日本時間）に [PR #139](https://github.com/shinp-dev/othello/pull/139) を main に反映。以下は作業時の実測と、再確認が必要になった場合の見方。

- **Cloudflare** の Workers & Pages → `chanriva-people-play` → ドメインで本番・プレビューの両 URL を無効化し、一覧で「アクティブなルートはありません」を確認。独自ドメイン、追加ルート、Cron、キュー、メールトリガーはなし。停止時点の過去24時間は Worker の呼び出しと Room の WebSocket 送受信がいずれも0件。既存接続の残数は未確認。[終了応答のコード](../cloudflare-people-play/retired.mjs) はリポジトリ上の保護策で、本番は公開経路を閉じた。HTTP 410 の応答を本番の合格条件にしない。
- **Supabase** では[対戦の停止](../supabase/migrations/20270101014232_retire_online_play.sql)と[旧補助関数の権限整理](../supabase/migrations/20270101015841_retire_legacy_match_helper_grants.sql)を適用。旧アプリから対戦用の関数19件・テーブル18件にアクセスできず、対戦通知3テーブルの Realtime 配信も停止したことを確認。日次レート集計は無効・実行中0件。停止作業でアカウント、棋譜、レート履歴、Research データを削除していない。[本番の読み取り確認](06_基盤・外部サービス/Supabase検証環境構築.md#本番の確認)を参照。
- **旧アカウントの削除** は `othello-admin` の10分間隔の設定と、停止後2回の期限判定・依頼確認の HTTP 200 を確認。確認時の稼働版は手動配備の `1ca5de58`。main の更新と管理用 Worker の配備は別に追跡する。メール到達から実削除までの一連の動作は今回未検証。
- **Research** は対戦終了時には収集許可が有効だった。翌日に次の対応を実施した。

### Research の停止記録

2027年1月2日（日本時間）に Supabase の有効ポリシーで `collection_enabled = false` を確認。検証待ち・集計中の処理は0件。GitHub Actions の毎時17分・47分の定期実行を廃止した。[実行履歴](https://github.com/shinp-dev/othello/actions/workflows/research-batch.yml) に新しい定期実行が増えないことが正常。

- 本番 DB の研究用棋譜と提供記録、局面・着手、集計世代とその参照を削除し、対象の11テーブルがすべて空であることを確認した。旧対戦の元棋譜、研究参加・同意履歴、アカウントはこの作業で削除していない。
- アプリは研究参加や集合統計を提供しない。端末の棋譜・検討・変化保存は Research から独立している。停止確認には[読み取り手順](03_研究データ/研究データ運用.md)を使う。

### 費用と変更管理

サービス停止・本番設定変更・データ削除には事前承認が必要。

請求確認時は Supabase のプラン・容量・転送量、Cloudflare のリクエスト・CPU・Durable Objects の時間とストレージ、Actions の実行時間、ドメイン更新料を照合する。処理停止だけで固定費が下がるとは限らない。稼働の有無は管理画面の利用実績・ジョブ履歴から確認する。

### 日常管理を増やさないために

- 期限・請求・ジョブ失敗・脆弱性の通知先とドメイン更新を確認しておく。障害時は旧版の削除依頼が滞留していないかも調べる。削除の動作確認は検証環境のテストアカウントで行う。
- LP には管理用の鍵を置かない。管理 Worker と Research の認証情報は各実行環境で管理し、失効や担当変更時に見直す。個人情報・トークン・棋譜を障害報告に添付しない。
- 版を更新するときは、同じ端末に残っている旧攻略済み情報が端末単位にまとまる点を確認する。旧設定値は維持する。棋譜・検討データは端末内にあり、再インストールやデータ消去では失われ得る。上書き更新で検証する。
