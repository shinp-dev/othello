# 気軽に遊ぶ ― 対戦相手の配信

日常の編集先は [chanriva-content の opponents/](https://github.com/shinp-dev/chanriva-content/tree/main/opponents)。
アプリのプロセス起動時に [opponents/index.json](https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/index.json) を照合し、端末にあるパックを再利用して不足分を取得する。メニューに入り直しても再取得しない。フォトブックは対戦相手ごとに1ページ。ルートのカード用 index や旧どうぶつ写真一覧は使わない。通常の追加に Android や LP の変更は不要。

## 追加・修正の手順

1. 配信リポジトリの作業ブランチで、1人分の既存パックを参考に `opponents/packs/<packId>/manifest.json` と `assets/` を用意する。[スキーマ](https://github.com/shinp-dev/chanriva-content/blob/main/opponents/schema/manifest.schema.json)に従い、フォルダー名とパック ID を一致させる。名前は英語必須、日本語推奨。公開済みの `(packId, playerId)` は攻略記録の鍵なので、改名や別人への流用を避ける。
2. 新規は `version: 1`。画像だけの修正、既存パックへの追加、過去の内容に戻す場合も **パックの version を上げる**。例えば v1 を修正したら v2 の ZIP を作り、v1 を残す。`schemaVersion` は 1 のまま。
3. `chanriva-content` 直下で次を実行する。初回は Python 3.12 の仮想環境で `python -m pip install -r scripts/opponent-requirements.txt` を実行する。

```sh
python scripts/opponents.py build
python scripts/opponents.py validate
python -m unittest discover -s scripts -p test_opponents.py
git status --short
```

4. 編集元、新しい `opponents/dist/<packId>-v<version>.zip`、生成された `opponents/index.json` を同じ変更に含めてレビューする。承認後の main 更新が配信に当たる。[配信側の CI](https://github.com/shinp-dev/chanriva-content/blob/main/.github/workflows/validate.yml) は main 更新時に生成物を書き戻す場合がある。
5. 配信後は検証用端末でアプリのプロセスを終了してから起動し、新しい相手を選んで1手打つ。準備済みの状態で通信を切って再起動し、同じ相手と再戦できることを確認する。

### 写真・順序・期間

- `portrait` にフォトブック用の写真を含める。v1 に限り、同じ ID のアプリ同梱写真があれば優先し、無ければ配信画像に戻る。v2 以降は配信画像を使用。結果画像は相手視点で、利用者の勝利時は `loseImage`、敗北・引き分け時は `winImage`。
- パックは `home.section`（FEATURED → CHALLENGES）、`home.order`、ID の順。パック内は `order`、ID の順。`requires` は互換用の攻略情報。未攻略でも全員と対局でき、待ったなしの勝利で攻略済みになる。
- 期間指定はオフセット付き日時で、`availableFrom` 以上、`availableUntil` 未満。端末時計で判定する。常設パックを少なくとも1つ残す。
- 上限は32パック、1パック64人。ZIP 32 MiB、展開後64 MiB、静止画1枚8 MiB・縦横各2048 px。例は `assets/portrait.webp`。拡張子の前は英小文字、数字、ハイフン、アンダースコアのみ。PNG・JPEG にも対応。

## 表示されないとき

「深く楽しむ → その他 → ちゃんりば について」で版とビルドを記録し、`adb logcat -s OpponentCatalog OfficialEvaluation` を開く。アプリのプロセスを起動するか「更新」を押して、配信と評価データのエラーを確認する。**アプリデータは消さない**。端末の棋譜も消える。

| 症状・ログ | 確認する箇所 |
| --- | --- |
| 全体が以前のまま | 配信先の main、index の構文、重複 ID、期間、端末時計。index 取得・検証失敗時は前回の一覧、無ければ同梱分を使う。 |
| 一部だけ古い・欠ける | 該当 ID の ZIP の HTTP 応答、サイズ、SHA-256、マニフェストと画像の一致を検証する。正常なパックは取り込まれ、失敗分は前版か同梱分があれば利用する。 |
| Cached pack is damaged | 通信を回復して「更新」を押すか、アプリのプロセスを再起動する。破損したパックは同じ版の ZIP でも再取得・検証後に修復できる。ログは修復前の破損検出時にも出るため、表示結果も確認する。 |
| 版の巻き戻し・同版の内容変更を拒否 | 配信済み ZIP を上書きせず、最大の配信済み版より大きい番号で再生成する。 |
| 一覧は開けるが動物と対局できない | [Edax 評価データ](https://github.com/abulmo/edax-reversi/releases/download/v4.4/eval.7z)の取得可否と空き容量を確認し、「更新」を押す。動物対戦と結果画面からのレビューには標準データが必要。[検討用データの適用範囲](README.md#評価データを使い分ける)も参照。 |

開発時の照合には Android ビルド環境と上記 Python 依存を使う。初回は `othello` で `./gradlew :app:testDebugUnitTest` を実行し、その後 `bash scripts/check-published-catalog.sh ../chanriva-content` で手元の配信ファイルをオフライン再生する。対象は [配信形式](../app/src/main/kotlin/com/example/othello/opponents/catalog/OpponentPackFormat.kt)、[保存・復旧](../app/src/main/kotlin/com/example/othello/opponents/catalog/OpponentPackRepository.kt)、[表示](../app/src/main/kotlin/com/example/othello/opponents/OpponentPhotobook.kt)、[攻略記録](../app/src/main/kotlin/com/example/othello/opponents/OpponentProgressStore.kt)。

### 2026年12月の再現結果

[配信データ 3ef3d94](https://github.com/shinp-dev/chanriva-content/tree/3ef3d948fb5762184c4b6c207baa843fca46db5c/opponents) は6パック13人、アプリ同梱は2パック9人。新規取得を想定し、追加1人分の ZIP だけを取得失敗にしたオフライン再現では、[改修前の main](https://github.com/shinp-dev/othello/blob/8c9765e4dc2e874d6a53997457ff00dcbd51ac4b/app/src/main/kotlin/com/example/othello/OpponentPackRepository.kt) は一括更新を破棄して9人に戻った。修正版では12人を読み込めた。Google Play 配信版の対応コミットと利用者の端末ログが未確認のため、報告された現象の原因は断定できない。

もう一つ、[11月22日のホーム実装](https://github.com/shinp-dev/othello/blob/52dc176/app/src/main/kotlin/com/example/othello/StandardModeNavigation.kt#L526-L560) は animal と lione-boss の2パックに入口を限定している。この世代では配信が成功しても他のパックに移動できない。12月の main の一括更新失敗とは独立した問題。新しい実装は表示可能な全パックのプレイヤーを列挙する。
