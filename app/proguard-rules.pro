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

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# Please add these rules to your existing keep rules in order to suppress warnings.
# This is generated automatically by the Android Gradle plugin.
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE

# 瘦身：不保留行号/源文件名调试信息（dex 更小；代价是崩溃堆栈无行号，如需定位崩溃可临时加回
# -keepattributes LineNumberTable,SourceFile 并用 mapping.txt 还原）

-dontwarn org.xmlpull.v1.**
-dontwarn org.kxml2.io.**
-dontwarn android.content.res.**
-dontwarn org.slf4j.impl.StaticLoggerBinder

-keep class org.xmlpull.** { *; }
-keepclassmembers class org.xmlpull.** { *; }

-keepclassmembers class kotlin.io.** { *; }

-keep class org.zeroturnaround.zip.** { *; }
-keep class net.lingala.zip4j.** { *; }

# Ktor references java.lang.management which is not available on Android
-dontwarn java.lang.management.**

# WebDAV（issue #91）：sardine-android 源码 vendor 进 app 后不再有库的 consumer rules，
# Simple XML 全靠反射读注解/字段名/泛型签名解析 PROPFIND 的 multistatus：
# - @Element/@ElementList 多数不写 name，XML 元素名取字段名，字段被 R8 改名就对不上；
# - @Root 不写 name 时根元素名取类名（Propfind/Multistatus 等）；
# - @ElementList(inline=true) 的条目类型靠字段泛型 Signature，签名被剥掉后
#   Simple XML 把条目类当原始类型找 Transform，报
#   "Transform of class <混淆类名> not supported"（正式包 WebDAV 拉取/推送探远端时触发，
#   debug 包不混淆所以正常；put/exists 不解析 XML，所以偶尔能推送成功一次）。
# EntityWithAnyElementConverter 还用 getMethod("set"+字段名) 反射调 setter。
# 因此模型类与 Converter 的类名/成员名/签名/注解必须原样保留。
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.thegrizzlylabs.sardineandroid.model.** { *; }
-keep class com.thegrizzlylabs.sardineandroid.util.** { *; }
-keep class org.simpleframework.xml.** { *; }
-dontwarn org.simpleframework.xml.**
-dontwarn javax.xml.namespace.**

# kotlinx.serialization 官方 R8 规则：reified decodeFromString/encodeToString 靠
# @Serializable 类的 companion serializer 反射查找（S3 同步模型、AI 历史/洞察/
# 标签备份、Skill、Room 附件 JSON 等都在用），混淆后找不到会报 serializer not found。
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.SerialName <fields>;
}