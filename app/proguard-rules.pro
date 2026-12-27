# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses, EnclosingMethod
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.northfield.pourscale.domain.**$$serializer { *; }
-keep,includedescriptorclasses class com.northfield.pourscale.data.**$$serializer { *; }
-keepclassmembers class com.northfield.pourscale.domain.** {
    *** Companion;
}
-keepclassmembers class com.northfield.pourscale.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.pourscale.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.northfield.pourscale.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities and database
-keep class com.northfield.pourscale.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Google Play Billing v8 AIDL/IPC classes
-keep class com.android.vending.billing.** { *; }
-keep class com.android.billingclient.api.** { *; }

# Keep Firebase AI Logic, Auth & Firestore models
-keepattributes Signature
-keepclassmembers class com.google.firebase.ai.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }

# Keep Glance widget & TileService components
-keep class com.northfield.pourscale.service.** { *; }
