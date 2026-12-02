-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.eugenem.randnotify.model.**$$serializer { *; }
-keepclassmembers class dev.eugenem.randnotify.model.** {
    *** Companion;
}
-keepclasseswithmembers class dev.eugenem.randnotify.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
