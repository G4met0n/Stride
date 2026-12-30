# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep @Serializable models, companions, and serializers in backup, domain, and updater packages
-keep @kotlinx.serialization.Serializable class com.meatproxy.habittracker.features.backup.domain.** { *; }
-keep @kotlinx.serialization.Serializable class com.meatproxy.habittracker.core.domain.model.** { *; }
-keep @kotlinx.serialization.Serializable class com.meatproxy.habittracker.features.updater.domain.** { *; }
-keepclassmembers class com.meatproxy.habittracker.features.backup.domain.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.meatproxy.habittracker.core.domain.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.meatproxy.habittracker.features.updater.domain.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve enum values() / valueOf() used by Room TypeConverters, DataStore, and backup restore
-keepclassmembers enum com.meatproxy.habittracker.core.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.meatproxy.habittracker.core.designsystem.theme.ThemeMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Jetpack Glance widgets, ActionCallbacks, and Hilt EntryPoint invoked reflectively / persisted by class name
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }
-keep interface com.meatproxy.habittracker.features.widgets.data.WidgetEntryPoint { *; }
