# Kotlinx serialization keeps generated serializers via its consumer rules.
-keepattributes *Annotation*, InnerClasses
-dontwarn org.jetbrains.annotations.**

# JNI entry points are resolved by class + method name (llama.cpp / libmtmd bridge).
-keep class com.shouji.notes.data.LocalTitleEngine { *; }
