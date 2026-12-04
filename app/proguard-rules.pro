# Keep kotlinx serialization models for Retrofit
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.cal.app.data.remote.**$$serializer { *; }
-keepclassmembers class com.cal.app.data.remote.** { *** Companion; }
