# Keep DragonBones (native bridging + GL surface)
-keep class com.dragonbones.** { *; }

# Keep Litho generated specs
-keep class **LithoComponent.** { *; }
-keep class com.facebook.litho.** { *; }
-keep class com.facebook.soloader.** { *; }
