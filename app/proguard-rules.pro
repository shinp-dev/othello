# This JNI bridge is linked through names exported by edax_jni.cpp.
-keep class com.example.othello.analysis.edax.NativeEdax { native <methods>; }
# The only supported Edax archive uses LZMA/LZMA2. Other optional Commons
# Compress codecs are absent from this application.
-dontwarn org.brotli.dec.**
-dontwarn com.github.luben.zstd.**
