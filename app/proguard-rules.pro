# Keep Room entities and OkHttp models safe under R8
-keep class com.aftabkhan.akcompanion.core.data.local.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
