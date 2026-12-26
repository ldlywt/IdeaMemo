plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            // 数据层（阶段 1）：Room KMP + 序列化 + 协程
            api(libs.androidx.room.runtime.kmp)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            // Android actual 后续阶段补（悬浮球/生物识别/分享等）
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

android {
    namespace = "com.ldlywt.note.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Room KSP：Android 与桌面（JVM）两端各生成一份实现
dependencies {
    add("kspAndroid", libs.androidx.room.compiler.kmp)
    add("kspJvm", libs.androidx.room.compiler.kmp)
}
