# 观象 Android 原生客户端
# 保留 Compose 运行时与 Gson 反射所需信息
-keep class com.guanxiang.app.data.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
