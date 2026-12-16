# Preserve line number information for Play Console crash stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep local notification helper for Android 13-16 alerts.
-keep class com.example.util.GlassCalcNotificationManager { *; }

# Keep data models used in JSON serialization/deserialization for history and preferences
-keep class com.example.calculator.CalculationRecord { *; }
-keep class com.example.calculator.BaseConversions { *; }
-keep class com.example.calculator.UnitCategory { *; }
-keep class com.example.ui.GraphFunctionEntry { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Kotlin Coroutines and Flow reflection guards
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Compose Runtime and ViewModel preservation
-keepclassmembers,allowobfuscation class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
