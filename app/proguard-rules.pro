# KiloBlade ProGuard / R8 Keep Rules

# MediaPipe Tasks Vision & JNI runtime callbacks
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-keepclassmembers class com.google.mediapipe.** {
    native <methods>;
}

# Protocol Buffers used internally by MediaPipe tasks
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**

# CameraX & Lifecycle
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# DataStore Preferences
-keep class androidx.datastore.** { *; }
