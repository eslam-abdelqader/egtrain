# EG.Train R8 / ProGuard configuration.
#
# Goal: the shipped APK stays around 800 KB like 1.9.7 did, instead of the
# ~2.4 MB an unshrunk d8 build produces.
#
# Run it with:  ./build.sh 94 1.9.9 out.apk r8
# (the fourth argument switches the dex step from d8 to R8 with this file).

# ---- the app's own entry points (named in AndroidManifest.xml) ----
-keep class eg.train.MainActivity { *; }
-keep class eg.train.WidgetConfig { *; }
-keep class eg.train.WidgetSmall { *; }
-keep class eg.train.WidgetMedium { *; }
-keep class eg.train.WidgetLarge { *; }
-keep class eg.train.TripService { *; }
-keep class eg.train.UpdateJob { *; }
-keep class eg.train.ApkProvider { *; }
-keep class eg.train.Fcm { *; }

# Android instantiates these by name, so their names must survive
-keepnames class eg.train.MainActivity
-keepnames class eg.train.WidgetConfig
-keepnames class eg.train.WidgetSmall
-keepnames class eg.train.WidgetMedium
-keepnames class eg.train.WidgetLarge
-keepnames class eg.train.TripService
-keepnames class eg.train.UpdateJob
-keepnames class eg.train.ApkProvider
-keepnames class eg.train.Fcm

# ---- Firebase ----
-keep class com.google.firebase.messaging.FirebaseMessagingService { *; }
-keep class * extends com.google.firebase.messaging.FirebaseMessagingService { *; }
-keep class com.google.firebase.iid.FirebaseInstanceIdReceiver { *; }
-dontwarn com.google.firebase.**


# Android instantiates these from AndroidManifest.xml / Firebase discovery by
# name; R8 never sees the manifest, so keep them explicitly. Without this the
# shipped APK lost ComponentDiscoveryService and FirebaseInitProvider.
-keep class com.google.firebase.components.ComponentDiscoveryService { *; }
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.firebase.components.** { *; }

# ---- keep the library rules the AARs ship with ----
-include aar-rules.pro

# ---- the library jars here are classes-only: their resource ids (R.*) live in
#      the AARs and are not in this build, so silence those, plus the optional
#      annotations the libraries mention but do not need at runtime.
-dontwarn androidx.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**
-dontwarn com.google.protobuf.**
-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**
