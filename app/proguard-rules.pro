# Sage ProGuard Rules

# Keep the accessibility service (instantiated by Android framework via reflection)
-keep class com.mossgreen.sage.service.AssistantService { <init>(); }

# Keep enum values used in JSON serialization via CommandType.valueOf()
-keepclassmembers enum com.mossgreen.sage.model.CommandType {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Rules for youtubedl-android (yt-dlp + ffmpeg)
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class io.github.junkfood02.youtubedl_android.** { *; }
-keep class com.arthenica.ffmpegkit.** { *; }
-dontwarn com.yausername.**

# Rules for OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Preserve line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Remove debug logging in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
