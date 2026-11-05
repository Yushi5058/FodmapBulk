# FodmapBulk ProGuard rules
-keep class com.fodmapbulk.app.data.local.** { *; }
-keep class com.fodmapbulk.app.data.remote.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.squareup.moshi.** { *; }
-keep class retrofit2.** { *; }
-dontwarn com.google.android.gms.**
