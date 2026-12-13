# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.csvocab.app.**$$serializer { *; }
-keepclassmembers class com.csvocab.app.** { *** Companion; }
