# 论坛客户端混淆规则（R8）
# 说明：客户端所有数据模型均为手写 JSONObject 解析，不依赖反射，因此可以放心混淆。
# 仅保留 Compose / Miuix / 系统组件运行必需项。

# 保留行号信息，便于线上崩溃定位（不保留源文件名）
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin 协程
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# 枚举序列化（JSONObject 手工解析，不需要保留数据类，但保留枚举 name/value 以防万一）
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Miuix 图标/组件若通过反射访问，保留其公共字段与方法（保守规则）
-keep class top.yukonga.miuix.** { *; }
-dontwarn top.yukonga.miuix.**

# 通知服务 / 接收器等 Android 组件由 AAPT 自动生成规则，无需额外保留
