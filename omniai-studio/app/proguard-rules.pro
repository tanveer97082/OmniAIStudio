# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Every @Serializable class in the app gets a generated $$serializer.
-keep,includedescriptorclasses class com.omniai.studio.**$$serializer { *; }
-keepclassmembers class com.omniai.studio.** {
    *** Companion;
}
-keepclasseswithmembers class com.omniai.studio.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Entities & DAOs
-keep class com.omniai.studio.data.local.** { *; }

# Media3 & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class androidx.media3.** { *; }
