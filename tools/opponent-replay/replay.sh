#!/usr/bin/env bash
# Inputs are read-only. Build the app's debug unit tests before invoking.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd -P)
repo=$(realpath "${1:?supply path to othello}")
catalog=$(realpath "${2:?supply path to chanriva-content}/opponents")
evalfile=$(realpath "${3:?supply path to Edax 4.4 eval.dat}")
gradle_cache=${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1
jdk=${JAVA_HOME:?set JAVA_HOME to JDK 17}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
printf '%s  %s\n' f8b2299612d9fa4414157e70e932636e33111c2602d0c2fc382a7d90ef21b792 "$evalfile" | sha256sum --check
mkdir jars
cp "$repo/app/build/intermediates/runtime_app_classes_jar/debug/bundleDebugClassesToRuntimeJar/classes.jar" jars/app.jar
cp "$repo/analysis/edax/build/intermediates/runtime_library_classes_jar/debug/bundleLibRuntimeToJarDebug/classes.jar" jars/edax.jar
cp "$repo"/{analysis/api,core/game,feature/{review,match,records}}/build/libs/*.jar jars/
cp "$gradle_cache"/{org.jetbrains.kotlin/kotlin-stdlib/2.2.10/*/*.jar,org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm/1.10.2/*/*.jar,org.jetbrains.kotlinx/kotlinx-serialization-*-jvm/1.9.0/*/*.jar} jars/
edax="$repo/third_party/edax/upstream/src"
bridge="$repo/analysis/edax/src/main/cpp"
cc -std=c17 -O1 -fPIC -I"$edax" -DEDAX_ANDROID_EMBEDDED=1 -D_GNU_SOURCE=1 -pthread -c "$edax/all.c" -o all.o
cc -std=c17 -O1 -fPIC -I"$edax" -DEDAX_ANDROID_EMBEDDED=1 -D_GNU_SOURCE=1 -pthread -c "$bridge/edax_android_bridge.c" -o bridge.o
c++ -std=c++17 -O1 -fPIC -I"$edax" -DEDAX_ANDROID_EMBEDDED=1 -I"$jdk/include" -I"$jdk/include/linux" -c "$bridge/edax_jni.cpp" -o jni.o
c++ -shared -pthread -o libedax_jni.so jni.o bridge.o all.o -lm
"$jdk/bin/javac" -d . -cp 'jars/*' "$here/Play.java"
"$jdk/bin/java" -Xmx320m -XX:ActiveProcessorCount=1 -Djava.library.path=. -cp '.:jars/*' Play "$catalog" "$evalfile"
