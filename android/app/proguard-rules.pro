# Keep AndroidSVG and Kotlin Serialization classes
-keep class com.caverock.androidsvg.** { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.lucianross.emojiwallpaper.model.**$$serializer { *; }
-keepclassmembers class com.lucianross.emojiwallpaper.model.** {
    *** Companion;
}
