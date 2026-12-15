# Nimbus Browser ProGuard rules.
# The app does not use reflection for its own code, so only keep the essentials.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.nimbus.browser.** {
    *** Companion;
}
-keepclasseswithmembers class com.nimbus.browser.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.nimbus.browser.**$$serializer { *; }
