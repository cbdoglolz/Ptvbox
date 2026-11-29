# Keep Ptvbox app classes & reflection hooks (SpiderBridge, Gson, Android components)
-keep class com.cbdog.ptvbox.** { *; }
-keep class com.github.catvod.** { *; }
-keep class com.fongmi.** { *; }
-keep class dalvik.system.** { *; }

# Keep Gson / JSON / Jsoup / BouncyCastle / Media3 / OkHttp
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keep class com.google.gson.** { *; }
-keep class org.jsoup.** { *; }
-keep class org.bouncycastle.** { *; }
-keep class androidx.media3.** { *; }

# Suppress harmless missing-class warnings from optional transitive deps
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
-dontwarn org.jsoup.**
-dontwarn com.google.gson.**
-dontwarn java.lang.invoke.**
-dontwarn javax.naming.**
-dontwarn javax.annotation.**
-dontwarn sun.misc.**
