# Add project specific ProGuard rules here.
# Keep Firebase model classes for Firestore serialization/deserialization
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keep class com.todoapp.taskmaster.data.model.** { *; }
