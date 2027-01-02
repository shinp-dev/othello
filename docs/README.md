# 現行設計と資料の入口

日常の更新は [対戦相手](opponent-packs.md) と [リアルイベント](operations.md) の手順を参照。アプリ本体を変更するときはこのページで実装を探し、[リリース手順](release.md) と [実機確認表](stabilization.md#配信前に実機で確認すること) を使う。

## 画面から実装を探す

[アプリ本体](../app/src/main/kotlin/com/example/othello/)の直下には Android の入口と保存対象の `Chapter` を置く。`MainActivity` はテーマとウィンドウ、`OthelloApplication` はプロセス内で共有するサービスを担当する。

| 変更したい箇所 | ディレクトリ | 最初に読むコード |
|---|---|---|
| 起動時の取得と再試行 | [startup](../app/src/main/kotlin/com/example/othello/startup/) | AppContentLoader |
| ホームと3つの入口 | [home](../app/src/main/kotlin/com/example/othello/home/) | HomeRoute、HomeScreen |
| フォトブック、攻略状況 | [opponents](../app/src/main/kotlin/com/example/othello/opponents/) | OpponentPhotobook、OpponentProgressStore |
| 対戦パックの形式・検証・保存 | [opponents/catalog](../app/src/main/kotlin/com/example/othello/opponents/catalog/) | OpponentPackFormat、OpponentPackRepository |
| 動物対戦と結果 | [opponents/match](../app/src/main/kotlin/com/example/othello/opponents/match/) | OpponentMatchScreen、OpponentMatchCoordinator、OpponentResultDialog |
| 勝つためのヒント | [tips](../app/src/main/kotlin/com/example/othello/tips/) | WinningTipsRoute |
| リアルイベント | [events](../app/src/main/kotlin/com/example/othello/events/) | RealEventFeed、RealEventRepository、RealEventScreen |
| 深く楽しむ、戻り先 | [study](../app/src/main/kotlin/com/example/othello/study/) | StudyHomeScreen、StudyRoute、StudyNavigation |
| ふたりで対局 | [study/twoplayer](../app/src/main/kotlin/com/example/othello/study/twoplayer/) | TwoPlayerMatchScreen |
| 棋譜一覧、レビュー、変化 | [study/review](../app/src/main/kotlin/com/example/othello/study/review/) | GameRecordsScreen、GameReviewScreen、RecordLabels |
| 任意盤面・画像入力 | [study/position](../app/src/main/kotlin/com/example/othello/study/position/) | PositionReviewInputScreen、BoardImageClassifier、PositionReviewScreen |
| 理論探求 | [study/theory](../app/src/main/kotlin/com/example/othello/study/theory/) | TheoryExplorationScreen、TheoryExplorationBoard |
| 対局・検討・共通設定 | [study/settings](../app/src/main/kotlin/com/example/othello/study/settings/) | MatchSettingsScreen、ReviewSettingsScreen、CommonSettingsScreen |
| 言語、情報、旧アカウント削除 | [study/about](../app/src/main/kotlin/com/example/othello/study/about/) | MoreScreen、AppInfoScreens |
| 盤面・操作・終局記録の監視 | [board](../app/src/main/kotlin/com/example/othello/board/) | CoordinateBoard、BoardSteps、ActiveMatches、MatchState |
| 共通表示、外部リンク | [ui](../app/src/main/kotlin/com/example/othello/ui/) | PaperPage、PageHeader、ExternalLink |
| 端末保存・破損行の退避 | [storage](../app/src/main/kotlin/com/example/othello/storage/) | LocalGameRecordPersistence、StoreFiles と各 FileStore |

## 変更時の注意点

- 起動時にパック一覧とイベント一覧を取得する。対戦パック本体は追加・更新・修復が必要なものだけ取得する。イベントは小さな一覧全体を更新し、表示中の期限も再確認する。標準評価データは端末上の正常なファイルを再利用する。画面移動では再取得せず、手動更新は失敗した系統に限る。
- 動物対戦は packId と playerId の組で特定する。初勝利・全員攻略の判定は攻略保存時に一度だけ行い、同じ結果をダイアログと効果音に使う。ふたり対局と動物対戦は `rememberMatchState` を通して終局記録を保存する。
- 「深く楽しむ」の各画面は `StudyRoute` の戻る処理を共有する。共通設定は呼び出し元へ戻る。レビューは棋譜一覧または元の動物対戦結果に戻る。直接開いたレビューではメモを結果画面へ返す。
- 盤面入力は手入力、画像または JSON に対応する。画像は端末内で正方形に切り抜いた8×8の明暗を判定する。読み取り後は石と手番を確認する。傾き・遠近・反射の自動補正は行わない。
- ルールは `core/game`、共通 UI は `core/designsystem`、対局は `feature/match`、保存形式は `feature/records`、検討は `feature/review`、理論探求は `feature/theory`。エンジンの契約は `analysis/api`、Edax と評価データの実装は `analysis/edax` に置く。認証と Research 同意の照会は行わない。

## 対局中に画面が作り直される場合

[ActiveMatches](../app/src/main/kotlin/com/example/othello/board/ActiveMatches.kt) は画面サイズの変更などで Activity が再作成されても、同一プロセス内の対局と「待った」の履歴を保持する。動物戦では相手の ID と結果も保持し、画面を開き直しただけで初勝利を再判定しない。AI の思考は旧画面で中断し、必要な場合は新しい画面で同じ局面からやり直す。

対局を抜けると保持を終了する。プロセス終了や端末再起動をまたいで途中局面を自動保存する機能はない。終局した棋譜は従来通り端末のファイルに保存する。

## 盤面下の操作と配色

- 「深く楽しむ」と動物戦のレビューに `StudyTheme` を適用。明るい入口は濃い青、暗い盤面は明るい青を使う。負の評価値は最善手でも赤。最善手は青枠で示す。エラーや削除の確認には注意色を使う。
- ふたりで対局は手番と「待った」の下に投了・新しい対局を配置。着手済みで終局前のやり直しは確認する。棋譜・任意盤面・理論探求では `BoardSteps` を盤面の直下に置き、前後移動を上段、保存や開始位置への復帰・指標選択を下段に置く。変化中は本譜の操作を隠し、破棄と保存を表示する。

## 対局後のレビュー

- 通常終局・投了・引き分けの結果に「この対局を振り返る」を表示。パスを除く自分の最後の着手直前から開始し、自分が一手も打っていなければ初期局面を表示する。「戻る」で元の結果に戻り、再戦や相手選択ができる。
- 終局記録は既存の保存処理で1回書く。レビューは同じIDと着手列を使用し、保存失敗時にも盤面を確認できる。メモの編集は元の保存が完了した後。失敗時は結果画面から再保存できる。変化だけが別の棋譜になる。
- 「深く楽しむ → 棋譜」では過去の記録を初手から開く。通常の対局中は候補手の評価値を出さない。レビューでは局面が変わると前の解析を中断し、手番側の各合法手を自動評価する。手動キャンセル後はボタンで再開できる。任意盤面の検討と理論探求は対局履歴を必要としない独立した入口として維持する。

## 評価データを使い分ける

標準データは `OfficialEvaluationDataManager` が取得・検証し、有効な保存分を次回以降も使う。「深く楽しむ → 共通設定」では手元の評価データを複数保存して切り替えられる。選択中の追加分を削除した場合は、標準データがあればそれに戻る。

| 入口 | 評価データ | 追加した定石 |
|---|---|---|
| 動物対戦・結果画面から直接開いたレビュー | 標準固定 | 使わない |
| 「深く楽しむ」の棋譜・任意盤面・理論探求 | `EdaxDataManager` が検討用に選択したデータ。初期値は標準 | 設定していれば使う |

同じ棋譜でも、開いた入口で使うデータが決まる。初回の取得失敗などで標準データがない場合、検討用の追加分を動物対戦に流用しない。

詳細は [Edax ビルド](05_解析エンジン/Edaxビルド.md)、[任意盤面の自動解析](05_解析エンジン/盤面検討自動解析.md)、[理論探求](05_解析エンジン/理論探求設計.md) を参照。

## 引継ぎ時に変えない値

| データ | 保存先と互換性 |
|---|---|
| 棋譜・メモ・変化 | local-game-records.jsonl。AI戦の任意項目 ai_opponent_name は対局時の表示名。名前のない旧記録は「AI」と表示し、名前を推定しない。旧 ONLINE_SAVED などは本人が端末へ保存した分を読める。RESEARCH_LINE は保存済みの変化の種別。サーバーの同意処理とは無関係。 |
| 任意盤面・理論探求 | position-reviews.jsonl と theory-exploration-session.json。読めない入力を空の内容で上書きしない。 |
| 攻略状況 | standard-ai-progress。端末上の旧ユーザー別 v2 と旧レベル番号を、パックが使える時点で端末単位の v3 へ移す。旧キーは残す。同じ端末を共有した場合、クリア・解放実績は合算される。氏名、メール、ログイン情報、端末固有IDは移さない。 |
| キャッシュ・解析 | standard-opponents/v1、standard-ai-evaluation、analysis/edax/standard/v1、edax-analysis、analysis/edax/slots/default。検討用の追加分は `ReviewImports` が SHA-256 ごとに管理し、従来の単一ファイルの設定も読み込む。 |

端末内データはアンインストール・ストレージ初期化で失われる。端末間同期、旧サーバー棋譜の新規取得、旧オンライン機能への接続は提供しない。旧アカウントは削除済み。既存リンクのため公式サイトに削除完了の案内を残す。Research の収集・定期集計は停止済み。対戦・観戦・交流とレートは提供を終了した。[外部サービスの運用](operations.md#外部サービスの管理)を参照。

## 端末のバックアップと移行

[マニフェスト](../app/src/main/AndroidManifest.xml) ではクラウドバックアップを無効にしている。Android 12 以降で OS が端末間の直接転送を許可する場合は [転送対象一覧](../app/src/main/res/xml/data_extraction_rules.xml) に限定する。対象は棋譜・変化、任意盤面、理論探求のセッション、攻略状況、対局・検討用の設定、手動で読み込んだ評価データ・定石。配信パック、イベント情報、標準評価データ、解析キャッシュは必要時に再取得・再作成する。

機種変更時の移行可否は端末や OS による。旧端末のデータは移行結果を確認するまで消さない。手動で追加したファイルは原本も保管する。保存先を変更する際は、旧データの読み込みと転送対象を一緒に見直す。

## 旧版の運営を引き継ぐ場合

旧版の問い合わせや障害対応では、まず [外部サービスごとの依存関係](operations.md#外部サービスの管理) を確認する。本番の稼働状況や設定は管理画面・実行履歴で別途確認する。

[対戦の停止記録](operations.md#オンライン対戦の停止記録)・[Supabase の検証](06_基盤・外部サービス/Supabase検証環境構築.md)・[Research 停止後の確認](03_研究データ/) が現行の確認先。

[サーバー対局資料](02_オンライン対局/)・[レーティング](04_レーティング/)・[過去の資料](09_履歴/) は履歴として参照する。[旧版一式](https://github.com/shinp-dev/othello/tree/8c9765e4dc2e874d6a53997457ff00dcbd51ac4b/docs)。
