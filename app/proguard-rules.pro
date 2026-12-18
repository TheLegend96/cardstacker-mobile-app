-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod

# kotlinx.serialization
-keep,includedescriptorclasses class com.deck.wallet.model.**$$serializer { *; }
-keepclassmembers class com.deck.wallet.model.** {
    *** Companion;
}

# Remove verbose debug logs in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
