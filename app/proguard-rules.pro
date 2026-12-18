# SQAppsFreezer R8 / ProGuard rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, MethodParameters

# ---- Shizuku (reflection-based) ----
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keepclassmembers class rikka.shizuku.Shizuku {
    public static <methods>;
}
-dontwarn rikka.shizuku.**

# Our engine reflects Hidl/Process methods at runtime.
-keep class com.sqappsfreezer.engine.** { *; }

# ---- Room ----
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# ---- Kotlin / coroutines ----
-dontwarn kotlinx.coroutines.**
-dontwarn org.jetbrains.annotations.**

# ---- Keep entry points / components ----
-keep class com.sqappsfreezer.MainActivity { *; }
-keep class com.sqappsfreezer.SQApplication { *; }
-keep class com.sqappsfreezer.watchdog.** { *; }
-keep class com.sqappsfreezer.engine.FreezeAccessibilityService { *; }

# ---- Data enums persisted by name/code ----
# AppEntry.engine stores EngineType.name; FreezeLevel is stored by code but
# keep its members so R8 renaming can never break stored values.
-keepclassmembers enum com.sqappsfreezer.data.FreezeLevel { *; }
-keepclassmembers enum com.sqappsfreezer.data.EngineType { *; }
-keep class com.sqappsfreezer.data.** { *; }
