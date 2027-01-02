# ==============================================================================
# Martin 2.0 — R8 / ProGuard Keep Rules (Room, Hilt, kotlinx.serialization)
# ==============================================================================

-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# ------------------------------------------------------------------------------
# kotlinx.serialization (JSON Backup & Restore DTOs + Serialized Entities/Enums)
# ------------------------------------------------------------------------------
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep all @Serializable classes, generated $$serializer classes, and Companion objects
-keep,includedescriptorclasses class com.martin.fitness.data.backup.** { *; }
-keep,includedescriptorclasses class com.martin.fitness.data.catalog.** { *; }
-keep,includedescriptorclasses class com.martin.fitness.data.update.** { *; }
-keep,includedescriptorclasses class com.martin.fitness.data.local.** { *; }
-keep,includedescriptorclasses class com.martin.fitness.domain.** { *; }
-keep,includedescriptorclasses class com.martin.fitness.ui.theme.ThemeSettings { *; }
-keep,includedescriptorclasses class com.martin.fitness.ui.theme.ThemeSettings$* { *; }
-keep,includedescriptorclasses class com.martin.fitness.ui.theme.DarkMode { *; }

# Coil image loader (WebP pose previews + disk cache)
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

# Keep enum names/methods for Room TypeConverters & kotlinx.serialization
-keepclassmembers enum com.martin.fitness.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ------------------------------------------------------------------------------
# Room Database & Generated Implementations
# ------------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keep class com.martin.fitness.data.local.**_Impl { *; }
-keepclassmembers class com.martin.fitness.data.local.Converters { *; }

# ------------------------------------------------------------------------------
# Hilt & Dagger
# ------------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class com.martin.fitness.**_HiltModules* { *; }
-keep class com.martin.fitness.**_Factory { *; }
-keep class com.martin.fitness.**_MembersInjector { *; }

# ------------------------------------------------------------------------------
# Jetpack Glance Home-Screen Widget & ActionCallbacks (reflection-instantiated)
# ------------------------------------------------------------------------------
-keep class com.martin.fitness.widget.** { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# ------------------------------------------------------------------------------
# WorkManager CoroutineWorkers (reflection-instantiated)
# ------------------------------------------------------------------------------
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
