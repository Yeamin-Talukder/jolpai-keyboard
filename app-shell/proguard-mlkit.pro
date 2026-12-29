# Full version only (the F-Droid version has no ML Kit).
# ML Kit on-device translation. ML Kit finds its parts at runtime by class name (component
# registrars listed in the manifest) and its native library calls back into Java classes by
# name, so R8 must not rename or strip them: with them shrunk, RemoteModelManager.getInstance()
# returned null and the translate box crashed the keyboard (2026-11-07).
-keep class com.google.mlkit.** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_translate.** { *; }
-keep class com.google.android.datatransport.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_**
