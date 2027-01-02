# リリース手順

## 確認できた履歴

| 対象 | versionName / versionCode | 根拠 |
|---|---|---|
| 旧配信版 | 0.2.2 / 6 | [Play Console の配信記録](https://play.google.com/console/u/0/developers/7702253686862009178/app/4974766140261225641/tracks/4698543106253256138/releases/4/details)。11月26日の記録。現在の全トラック最大値は提出前に再照合する。 |
| 着手時の main | 0.2.1 / 5 | [8c9765e の設定](https://github.com/shinp-dev/othello/blob/8c9765e4dc2e874d6a53997457ff00dcbd51ac4b/app/build.gradle.kts)。12月5日。 |
| 製品版 | 0.3.0 / 7 | 2027年1月1日に Play Console の「100%・Play で公開中」を確認。最低対応コードは [7](../landing-page/wrangler.toml)。提出した AAB の SHA と Git の対応は未照合。 |

2026年12月29日に GitHub の120ブランチの到達可能な履歴で app/build.gradle.kts の変更を調査。0.2.2 / 6 の設定、タグ、GitHub Releases は見つからなかった。Actions 成果物名453件にも該当する APK / AAB はなかった。[11月22日の画面](https://github.com/shinp-dev/othello/blob/52dc176/app/src/main/kotlin/com/example/othello/StandardModeNavigation.kt#L526-L560) は2パック固定。当日の該当コミットは 0.2.1 / 5 で、これを配信版と断定できない。

本人の旧端末の「アプリ情報」の Build 表示、または当時の提出用 AAB とビルドログを取得できた場合は、埋込 SHA と Git 履歴を照合する。dirty や不明の表示ではコミットだけから完全再現できない。インストール済みの分割 APK とアップロード用 AAB は別のファイル。証明書も Play のアプリ署名とアップロード鍵を区別する。

## CI の使い分け

- 普段は main 宛ての PR で [CI](../.github/workflows/ci.yml) が差分を検査する。同じ PR に追記すると古い実行は中止する。push 単独やマージ後には実行しないため、main へ直接 push せず PR を使う。
- [変更箇所の判定](../scripts/ci-scope.py) は、Android、公式サイト、管理 Worker、SQL、ローカル DB を分け、共有データに関わる検査も選ぶ。文書のみの変更は判定だけで終了する。通常の Android 変更は JVM・debug 単体テスト、Lint、端末テストのコンパイル、依存境界、同梱コンテンツを検査する。Gradle・ネイティブ・リリース手順の変更時は未署名の候補作成まで行う。
- リリース前は GitHub Actions → CI → Run workflow で対象ブランチを選び、未署名 APK・AAB と Web・サーバーを含む全件を検査する。CI 自体を変更した PR でも全件が走る。署名、公開、本番 DB への接続は行わない。
- 実際の配信パックは [別リポジトリを用意して検査](opponent-packs.md) する。CI に配信元がない場合、該当の2件はスキップされる。画面の配置・操作は手動の [Android screen checks](../.github/workflows/android-screens.yml) と [実機の確認表](stabilization.md) で確認する。

## 候補を作る

リポジトリ直下、変更のない専用ブランチで作業する。環境は [README](../README.md) に加え Bash、Python 3、PowerShell 7 が必要。CI で作成した一時ファイルは配信用に使わず、確認したコミットで以下を行う。

1. `bash scripts/release-candidate.sh unsigned` を実行。署名用の環境変数を渡さない。debug APK はテスト用端末の新規インストールに限る。署名が異なる Play 版は上書きできない。既存データがある端末ではアンインストールしない。
2. 端末で [確認表](stabilization.md) を実施する。リリース構成は R8 とリソース縮小を有効にしている。JNI・評価ファイルの展開・画像読込・棋譜復元を最適化後のビルドでも確認する。
3. 正式鍵のある環境で `CHANRIVA_UPLOAD_KEYSTORE_PATH`（絶対パス）、`CHANRIVA_UPLOAD_KEY_ALIAS`、`CHANRIVA_UPLOAD_STORE_PASSWORD`、`CHANRIVA_UPLOAD_KEY_PASSWORD` の4変数を秘密管理から設定し、`bash scripts/release-candidate.sh signed` を実行。鍵や値は Git・ログ・チャットへ出さない。既定のアップロード証明書 SHA-256 と Console を照合する。失敗時は鍵を作り直したり検証を無効化したりしない。[過去の不一致記録](../store-assets/release-manifest.md) は旧成果物の履歴。
4. `app/build/outputs/` の `release-<code>-<sha>-signed.json`、`bundle/release/app-release.aab`、`mapping/release/mapping.txt` と署名検査ログを版別に非公開保管。記録には完全な Git SHA、版、署名区分、各ファイルの SHA-256 が入る。アプリ情報で短縮 SHA を確認する。同じ手順・依存での再ビルドを目的とし、署名日時まで含むバイトの一致は前提にしない。

## 最終承認後のみ

- Play Console の要対応項目・対象 API・16 KB・Android vitals の DEX 最適化・データセーフティ・アカウント削除URL・プライバシー・ストア素材を再確認する。対象 SDK は36。チェック先は [対象 API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=ja)、[16 KB](https://developer.android.com/guide/practices/page-sizes)、[DEX](https://developer.android.com/google/play/vitals/code-optimization)、[アカウント削除](https://support.google.com/googleplay/android-developer/answer/13327111?hl=ja)。
- 配信権限を確認し、署名済み候補で内部テストと **旧版からの上書き更新** を行う。データ損失・起動不能・削除完了案内のリンク切れがあれば配信を止める。復旧は配信の拡大を停止し、互換性を確認した修正版をより大きい code で提出する。
- 本番は段階配信。公開後は配信トラック・時刻・実際の versionCode・提出ファイルのハッシュ・対応コミットを照合し記録する。承認されたソースのみタグ付けする。
- main への反映で LP の自動デプロイが走り得る。アプリと公開情報が食い違わないよう、事前に連携設定と以前のデプロイへの復旧手順を確認する。旧版の起動設定と削除完了案内の URL を維持する。旧認証画面や受付 API を再公開しない。[停止済みの対戦専用 Worker](operations.md#外部サービスの管理) は配備対象から外す。旧版の最低対応コードを変える場合は、対象版の配信状況と既存利用者への影響を確認して承認を得る。
