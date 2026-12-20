# LiteRT-LM (AI coach runtime) ships no keep rules, but its native code calls back into its Java classes
# by name (JNI callbacks, message and tool types). Keep the whole package as is.
-keep class com.google.ai.edge.litertlm.** { *; }
-keepclassmembers class * {
    native <methods>;
}
