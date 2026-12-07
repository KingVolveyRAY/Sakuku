# Keep kotlinx.serialization models for JSON Backup/Restore
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sakuku.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.sakuku.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.sakuku.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
