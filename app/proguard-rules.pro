# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# LibXposed API 102 rules
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Preserve feature & virtual UI class names for HookRegistry / DiagnosticsBuilder & deterministic Hot Reload IDs
-keepnames class io.github.fzer0x.televipx.features.**
-keepnames class io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer
-keepnames class io.github.fzer0x.televipx.settings.**
-keepnames class io.github.fzer0x.televipx.Clients.Telegraph

# Reflection-resolved client adapters and ArgsResolver targets
-keep class io.github.fzer0x.televipx.Clients.** { *; }

# Gson obfuscation mapping models
-keep class io.github.fzer0x.televipx.obfuscate.struct.** { *; }

# DexKit JNI native methods
-keep class org.luckypray.dexkit.** { *; }
-dontwarn org.luckypray.dexkit.**

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile