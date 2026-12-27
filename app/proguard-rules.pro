# Dayleaf R8 / ProGuard rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Android entry points, widgets, receivers, and JobServices
-keep public class com.example.MainActivity { *; }
-keep public class com.example.widget.** { *; }
-keep public class com.example.notifications.** { *; }
-keep public class com.example.data.sync.DayleafBackgroundSyncService { *; }

# Keep Health Connect, Biometrics, and Google Play Services classes
-keep class androidx.health.connect.** { *; }
-keep class androidx.biometric.** { *; }
-keep class com.google.android.gms.** { *; }

# OkHttp / Conscrypt optional warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
