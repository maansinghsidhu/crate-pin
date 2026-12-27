# R8 keep rules for CratePin
-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.coroutines.debug.**
-dontwarn kotlinx.serialization.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**

-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# Room Database & Glance AppWidget
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    <init>();
}

# Preserve Credential Manager + Google Identity reflection targets in Play release builds
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
