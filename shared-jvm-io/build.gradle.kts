// Android 与桌面共用的 JVM/Java 源码（sardine WebDAV 客户端等）。
// 放在独立纯 JVM 模块，避免 KMP 模块的 withJava() 与 com.android.library 冲突。
plugins {
    java
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(libs.okhttp)
    implementation(libs.simple.xml)
}
