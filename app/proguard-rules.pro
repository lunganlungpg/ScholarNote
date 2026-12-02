# Keep Room database, entities, Hilt modules & Kotlin serialization models under R8 release builds
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Kotlinx Serialization serializers and @Serializable payloads
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep @kotlinx.serialization.Serializable class com.scholarnote.** { *; }
-keepclassmembers class com.scholarnote.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.scholarnote.**$$serializer {
    static <fields>;
}

-dontwarn kotlin.reflect.**
-dontwarn kotlinx.serialization.**
