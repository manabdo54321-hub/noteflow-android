# --- Gson: الموديلات بتتملي بالـ reflection، لازم أسماء الحقول تفضل زي ما هي ---
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.noteflow.app.features.ai.data.Groq* { *; }

# --- OkHttp / Gson: تحذيرات مش مؤثرة على التشغيل ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Room و Hilt بيجيبوا قواعدهم بنفسهم، بس بنأكد على أسماء الكيانات ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# --- CrashHandler بيقرا اسم الكلاس من الـ stack trace، فمحتاجين الأسماء ---
-keepnames class com.noteflow.app.** { *; }

# --- WebView bridge: أي method بتتنادى من JavaScript لازم تفضل ---
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# --- Tink (تبعية security-crypto) بيستعمل تعليقات errorprone مش موجودة وقت R8 ---
-dontwarn com.google.errorprone.annotations.**
