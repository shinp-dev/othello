# 全対戦相手のオフライン対局確認

Linux x86_64、JDK 17、GCC/G++、Bash と Android SDK を使用。Android 用のビルドを一度実行し、同じ Gradle キャッシュと JAVA_HOME で確認する。

1. othello で `./gradlew :app:testDebugUnitTest :analysis:edax:testDebugUnitTest` を実行。
2. chanriva-content を別途チェックアウトする。今回の照合対象は 3ef3d94。
3. [Edax 4.4 の公式評価データ](https://github.com/abulmo/edax-reversi/releases/download/v4.4/eval.7z) を手元に展開する。配布物には含めない。
4. `bash replay.sh /path/to/othello /path/to/chanriva-content /path/to/eval.dat` を実行する。以後のネット接続は不要。

アプリのデバッグ用クラスで index、ZIP 内の manifest、AI 設定を読み、同一ソースから Linux 向けにビルドした Edax JNI と対局する。各対戦相手で黒は乱数シード固定の合法手、白は製品の OpponentAiEngine。パスを含めて終局と白の全着手の合法性を検証する。AI の選択により手数や勝敗は変動し得る。配信経路と画像・署名は別途検証する。Android 実機や APK 内の JNI に対する試験は別途必要。
