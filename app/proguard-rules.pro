-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod

# kotlinx.serialization
-keep,includedescriptorclasses class com.deck.wallet.model.**$$serializer { *; }
-keepclassmembers class com.deck.wallet.model.** {
    *** Companion;
}

# ML Kit Document Scanner & Firebase ComponentRegistrar (R8 full mode strips constructors/registrars otherwise)
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.mlkit.common.** { *; }
-keep class com.google.mlkit.vision.documentscanner.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_document_scanner.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }

# Remove verbose debug logs in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
