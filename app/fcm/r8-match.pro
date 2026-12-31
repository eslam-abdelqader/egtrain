# "Version B" profile: shrink like the reference 1.9.7 build did.
#
# The reference APK carries ~2,369 classes and ~1,517 of them are com/google/*,
# i.e. its author kept the whole Google/Firebase library set and only trimmed
# androidx/kotlin. Our aggressive profile dropped com/google to ~169 classes,
# which is a much bigger code difference from what users already run than
# necessary. This profile keeps the Google libraries intact and lets R8 trim
# everything else, so the shipped dex stays close to the reference.
-include r8.pro

# keep every Google/Firebase class (renaming still allowed) so the code surface
# matches the reference build instead of a stripped-down variant
-keep,allowobfuscation class com.google.** { *; }
-keep,allowobfuscation class com.google.android.gms.** { *; }

# The R classes the library code reads (com.google.android.gms.common.R$string) must survive
# shrinking; renaming is fine because every reference to them is a compiled getstatic that R8
# rewrites. This goes last so the allowobfuscation rule above cannot shrink them away.
-keep,allowobfuscation class **.R { *; }
-keep,allowobfuscation class **.R$* { *; }
