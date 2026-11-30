# Reglas ProGuard / R8 para Núcleo VANTS Android
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class com.vants.app.domain.** { *; }
-keep class com.vants.app.data.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.zxing.**
