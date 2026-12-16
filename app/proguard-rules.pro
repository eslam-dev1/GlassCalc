# Preserve line number information for Play Console crash stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep local notification helper for Android 13-16 alerts.
-keep class com.example.util.GlassCalcNotificationManager { *; }
