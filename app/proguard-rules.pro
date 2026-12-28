-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.quicklink.hyundai.**$$serializer { *; }
-keepclassmembers class com.quicklink.hyundai.** {
    *** Companion;
}
-keepclasseswithmembers class com.quicklink.hyundai.** {
    kotlinx.serialization.KSerializer serializer(...);
}
