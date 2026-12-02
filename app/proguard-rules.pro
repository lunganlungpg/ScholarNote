# Keep Room entities & Kotlin serialization models if needed in future releases
-keepattributes *Annotation*
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn kotlin.reflect.**
