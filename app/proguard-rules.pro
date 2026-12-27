# R8 rules for the Music release build (R8 full mode).
# Compiled manifest components are kept by AAPT rules; widget action callbacks are instantiated
# reflectively by Glance's broadcast receiver, so their names and no-arg constructors must survive.

-keep class com.zonehunterx.kaanch.MainActivity { *; }
-keep class com.zonehunterx.kaanch.MusicApp { *; }
-keep class com.zonehunterx.kaanch.playback.PlaybackService { *; }
-keep class com.zonehunterx.kaanch.widget.MiniWidgetReceiver { *; }
-keep class com.zonehunterx.kaanch.widget.SquareWidgetReceiver { *; }
-keep class com.zonehunterx.kaanch.widget.WideWidgetReceiver { *; }
-keep class com.zonehunterx.kaanch.widget.QuickTile { *; }
-keep class com.zonehunterx.kaanch.widget.WidgetToggle { <init>(); *; }
-keep class com.zonehunterx.kaanch.widget.WidgetNext { <init>(); *; }
-keep class com.zonehunterx.kaanch.widget.WidgetPrevious { <init>(); *; }

# Widget providers extend Glance classes that are constructed from the manifest receiver.
-keep class com.zonehunterx.kaanch.widget.MiniWidget { *; }
-keep class com.zonehunterx.kaanch.widget.SquareWidget { *; }
-keep class com.zonehunterx.kaanch.widget.WideWidget { *; }

# TagLib JNI bridge: native methods look up Java class and method names at runtime.
-keep class com.kyant.taglib.** { *; }
-keepclasseswithmembernames class com.kyant.taglib.** { native <methods>; }

# kotlinx.serialization: keep generated serializers and Companion.serializer() lookups.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers class com.zonehunterx.kaanch.** {
    *** Companion;
}
-keepclasseswithmembers class com.zonehunterx.kaanch.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.zonehunterx.kaanch.**$$serializer { *; }
-keep class kotlinx.serialization.json.** { *; }
-dontnote kotlinx.serialization.**

# Room generated DAO/database implementations are resolved by name.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class * implements androidx.room.Dao { *; }

# Media3 / Guava / Glance optional dependencies that are not bundled in this offline app.
-dontwarn com.google.common.**
-dontwarn androidx.media3.**
-dontwarn androidx.glance.**
-dontwarn kotlinx.coroutines.**
