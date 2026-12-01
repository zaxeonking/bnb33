# Aturan R8 untuk build release.
# Compose, OkHttp, coroutines, dan DataStore membawa aturan consumer sendiri; yang perlu ditambah
# hanya kelas @Serializable milik aplikasi (kotlinx.serialization) dan peringatan opsional OkHttp.

-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt

# kotlinx.serialization: pertahankan serializer yang dihasilkan untuk model aplikasi.
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.bnbcemilan.app.**$$serializer { *; }
-keepclassmembers class com.bnbcemilan.app.** { *** Companion; }
-keepclasseswithmembers class com.bnbcemilan.app.** { kotlinx.serialization.KSerializer serializer(...); }

# OkHttp memeriksa provider TLS opsional lewat refleksi; tidak ada di semua perangkat.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
