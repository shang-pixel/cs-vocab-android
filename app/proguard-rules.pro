# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.csvocab.app.**$$serializer { *; }
-keepclassmembers class com.csvocab.app.** { *** Companion; }

# Keep Room database generated implementations & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
