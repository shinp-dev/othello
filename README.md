# ちゃんりば / CHANRIVA

アカウントなしで遊べる Android リバーシ。端末で対局し、棋譜を残して検討する。

## 日常の更新

| 作業 | 編集先 | 手順 |
|---|---|---|
| 対戦相手を追加・更新する | [chanriva-content の opponents/packs](https://github.com/shinp-dev/chanriva-content/tree/main/opponents/packs) | [パックの作成・検査・障害対応](docs/opponent-packs.md) |
| リアルイベントを掲載・訂正する | [chanriva-events の events.json](https://github.com/shinp-dev/chanriva-events/blob/main/events.json) | [開催期間・表示期限・確認方法](docs/operations.md) |

それぞれの配信リポジトリで作業ブランチを使う。main への反映が配信になる。通常の追加にアプリの再リリースや公式サイトの更新は不要。

## アプリの構成

| ホーム | 主な画面 | コードの入口 |
|---|---|---|
| 気軽に遊ぶ | 対戦相手ごとのフォトブック、AI対戦、結果・攻略、終局からの棋譜レビュー、勝つためのヒント | [OpponentPhotobook](app/src/main/kotlin/com/example/othello/opponents/OpponentPhotobook.kt)・[OpponentMatchScreen](app/src/main/kotlin/com/example/othello/opponents/match/OpponentMatchScreen.kt)・[WinningTipsRoute](app/src/main/kotlin/com/example/othello/tips/WinningTipsRoute.kt) |
| 人と楽しむ | リアルイベントの一覧・詳細・主催者リンク | [RealEventScreen](app/src/main/kotlin/com/example/othello/events/RealEventScreen.kt) |
| 深く楽しむ | 1台でふたり対局、任意盤面の入力・画像取込、解析、変化保存、理論探求、棋譜一覧・レビュー、対局・検討・共通設定、言語・情報・プライバシー・ライセンス | [StudyHomeScreen](app/src/main/kotlin/com/example/othello/study/StudyHomeScreen.kt)・[StudyRoute](app/src/main/kotlin/com/example/othello/study/StudyRoute.kt) |

初回起動時に、対戦相手・リアルイベント・Edaxの標準評価データをまとめて準備する。取得には通信が必要。失敗時は「更新」で再試行できる。取得済みのデータ、端末内のふたり対局、手入力、棋譜・変化の表示と保存はオフラインでも使える。旧アカウントは削除済み。「深く楽しむ → その他」から削除完了の案内を開ける。

動物対戦と結果画面の「この対局を振り返る」では標準評価データを使う。「深く楽しむ → 共通設定」で追加した評価データを使って同じ対局を検討するには、「深く楽しむ → 棋譜」から開く。

## 保守・リリース

- [画面から実装を探す](docs/README.md) ／ [起動時の準備](app/src/main/kotlin/com/example/othello/startup/AppContentLoader.kt) ／ [画面遷移](app/src/main/kotlin/com/example/othello/home/HomeRoute.kt)
- [ビルド・署名・公開判断](docs/release.md) ／ [引継ぎ・実機確認](docs/stabilization.md) ／ [外部サービスの管理](docs/operations.md#外部サービスの管理) ／ [オンライン対戦の停止記録](docs/operations.md#オンライン対戦の停止記録)
- [公式サイト](landing-page/README.md) ／ [Google Play・共有用画像](store-assets/README.md)

### 開発環境と確認コマンド

JDK 17、Android SDK 36、Build Tools 36.0.0、NDK 27.3.13750724、CMake 3.22.1。ANDROID_HOME を設定し、リポジトリの Gradle Wrapper を使う。以下の確認には Python 3 と PowerShell 7 も使用する。アプリには認証用の環境変数やサーバーの起動は不要。

```sh
./gradlew test lint :app:compileDebugAndroidTestKotlin
python3 tools/check_opponent_baseline.py
pwsh -NoProfile -File scripts/check-boundaries.ps1
```

main 宛ての PR では変更した範囲を自動検査する。手元で APK を作るときは `./gradlew :app:assembleDebug`、リリース前の全件検査は [CI の使い分け](docs/release.md#ci-の使い分け) を参照。

[GPL v3](LICENSE) ／ [依存ライブラリと Edax](NOTICE.md) ／ [効果音](THIRD_PARTY_AUDIO.md)
