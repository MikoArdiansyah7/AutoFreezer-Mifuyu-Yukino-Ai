# Preserve Shizuku AIDL and UserService classes during release builds
-keep class com.example.shizuku.** { *; }
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
