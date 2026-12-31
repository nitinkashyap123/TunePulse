-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.mozilla.javascript.**

-keep class org.schabi.newpipe.extractor.** { *; }
-keep class com.grack.nanojson.** { *; }
-keep class org.jsoup.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn org.schabi.newpipe.extractor.**
-dontwarn org.jsoup.**
-dontwarn com.google.protobuf.**
-dontwarn javax.annotation.**

-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

-keepattributes Signature
-keepattributes *Annotation*
-keep class com.nitinkashyap.spottune.data.model.** { *; }
-keep class com.nitinkashyap.spottune.data.local.** { *; }
-keep class com.nitinkashyap.spottune.data.update.** { *; }

-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

-dontwarn okhttp3.**
-dontwarn okio.**

