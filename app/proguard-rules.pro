# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep,includedescriptorclasses class id.kawanternak.app.**$$serializer { *; }
-keepclassmembers class id.kawanternak.app.** {
    *** Companion;
}
# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
