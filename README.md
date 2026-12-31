# ちゃんりば / CHANRIVA

アカウントなしで遊べる Android リバーシ。端末で対局し、棋譜を残して検討する。日常の更新は対戦相手とイベントの2種類。

| ホーム | 主な画面 | コードの入口 |
|---|---|---|
| 気軽に遊ぶ | 対戦相手ごとのフォトブック、AI対戦、結果・攻略、終局からの棋譜レビュー、勝つためのヒント | [OpponentPhotobook](app/src/main/kotlin/com/example/othello/opponents/OpponentPhotobook.kt)・[OpponentMatchScreen](app/src/main/kotlin/com/example/othello/opponents/match/OpponentMatchScreen.kt)・[WinningTipsRoute](app/src/main/kotlin/com/example/othello/tips/WinningTipsRoute.kt) |
| 人と楽しむ | リアルイベントの一覧・詳細・主催者リンク | [RealEventScreen](app/src/main/kotlin/com/example/othello/events/RealEventScreen.kt) |
| 深く楽しむ | 1台でふたり対局、任意盤面の入力・画像取込、解析、変化保存、理論探求、棋譜一覧・レビュー、対局・検討・共通設定、言語・情報・プライバシー・ライセンス | [StudyHomeScreen](app/src/main/kotlin/com/example/othello/study/StudyHomeScreen.kt)・[StudyRoute](app/src/main/kotlin/com/example/othello/study/StudyRoute.kt) |

[起動時の準備](app/src/main/kotlin/com/example/othello/startup/AppContentLoader.kt)・[画面遷移](app/src/main/kotlin/com/example/othello/home/HomeRoute.kt)と[現行設計](docs/README.md)を起点にする。運営時は以下だけを参照する。

- [対戦相手の追加と障害対応](docs/opponent-packs.md)／[イベント掲載と外部サービス管理](docs/operations.md)
- [ビルド・署名・公開判断](docs/release.md)／[今回の作業状況と再開手順](docs/stabilization.md)
- [公式サイト](landing-page/README.md)／[Google Play・共有用画像](store-assets/README.md)

## 開発

JDK 17、Android SDK 36、Build Tools 36.0.0、NDK 27.3.13750724、CMake 3.22.1。ANDROID_HOME を設定し、リポジトリの Gradle Wrapper を使う。以下の確認には Python 3 と PowerShell 7 も使用する。アプリには認証用の環境変数やサーバーの起動は不要。

```sh
./gradlew test lint :app:compileDebugAndroidTestKotlin
python3 tools/check_opponent_baseline.py
pwsh -NoProfile -File scripts/check-boundaries.ps1
```

main 宛ての PR では変更した範囲を自動検査する。手元で APK を作るときは `./gradlew :app:assembleDebug`、リリース前の全件検査は [CI の使い分け](docs/release.md#ci-の使い分け) を参照。

初回起動時に、対戦相手・リアルイベント・Edaxの標準評価データをまとめて準備する。取得には通信が必要。失敗時は「更新」で再試行できる。取得済みのデータ、端末内のふたり対局、手入力、棋譜・変化の表示と保存はオフラインでも使える。旧アカウントの削除窓口は「深く楽しむ → その他」にある。

動物対戦と結果画面の「この対局を振り返る」では標準評価データを使う。「深く楽しむ → 共通設定」で追加した評価データを使って同じ対局を検討するには、「深く楽しむ → 棋譜」から開く。

[GPL v3](LICENSE) ／ [依存ライブラリと Edax](NOTICE.md) ／ [効果音](THIRD_PARTY_AUDIO.md)
