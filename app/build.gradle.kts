
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinx.serialization)
    id("kotlin-parcelize") // Add this line
}

android {
    namespace = "com.ldlywt.note"
    compileSdk = 36

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    defaultConfig {
        applicationId = "com.ldlywt.note"
        minSdk = 26
        targetSdk = 36
        versionCode = 400
        versionName = "4.0.0"
        vectorDrawables {
            useSupportLibrary = true
        }

    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        // 本地从 local.properties 读取；CI 从环境变量 / Secrets 读取。
        // 两者都缺失时不创建 release signingConfig，避免 GitHub Actions 配置阶段崩溃。
        val localProps = Properties().apply {
            val localFile = project.rootProject.file("local.properties")
            if (localFile.exists()) localFile.inputStream().use { load(it) }
        }
        val env = System.getenv()
        val keyPath = env["KEYSTORE_FILE"] ?: localProps.getProperty("key.file")
        val keyAliasValue = env["KEY_ALIAS"] ?: localProps.getProperty("keyAlias")
        val keyPasswordValue = env["KEY_PASSWORD"] ?: localProps.getProperty("keyPassword")
        val storePasswordValue = env["STORE_PASSWORD"] ?: localProps.getProperty("storePassword")
        val keystoreFile = keyPath?.takeIf { it.isNotBlank() }
            ?.let { project.rootProject.file(it) }
            ?.takeIf { it.exists() }

        if (keystoreFile != null && !keyAliasValue.isNullOrBlank() &&
            !keyPasswordValue.isNullOrBlank() && !storePasswordValue.isNullOrBlank()
        ) {
            create("release") {
                storeFile = keystoreFile
                storePassword = storePasswordValue
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue

                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        release {
            isShrinkResources = true
            isMinifyEnabled = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isShrinkResources = false
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }

    }
    applicationVariants.all {
        val variant = this
        variant.outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { output ->
                val outputFileName = "IdeaMemo-${variant.baseName}-${variant.versionName}.apk"
                println("OutputFileName: $outputFileName")
                output.outputFileName = outputFileName
            }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}


dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    // App/MainActivity 直接使用 AppCompatActivity/AppCompatDelegate，
    // 显式声明（此前仅靠 google material 的传递依赖，shared 的 appcompat 是 implementation 不外露）
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.foundation.layout.android)

    // DataStore 已迁 shared（KMP 版 datastore-preferences-core，经 :shared 传递）

    // icons
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.material)

    // 导航已迁 shared（KMP navigation-compose，阶段 5），经 :shared 传递

    // 阶段 2：Hilt -> Koin（shared 的 sharedModule + app 的 appModule）
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)
    // Tools.kt 的 SAF 目录遍历（原为传递依赖，现显式声明）
    implementation(libs.androidx.documentfile)

    // Coil 3 KMP 已迁 shared（阶段 4），app 经 :shared 传递依赖

    // room 已迁 shared（Room 2.7.2 KMP），app 经 :shared 传递依赖


    // splash screen
    implementation(libs.androidx.splashscreen)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // ktor
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.logging)
    implementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.client.mock)
    implementation(libs.ktor.serialization.kotlinx.json)

    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)

    // serialization
    implementation(libs.kotlinx.serialization.json)

    // Slf4j
    implementation(libs.slf4j.api)
    implementation(libs.slf4j.simple)

    // OkHttp：Tools.kt 仍在 app 使用；S3/sardine 的 OkHttp 在 shared jvmCommon
    implementation(libs.okhttp)
    // zt-zip / simple-xml / jsoup 已随导入导出与 sardine 迁入 shared jvmCommon

    // 日历已换 KMP 版 compose-multiplatform（shared，阶段 5），
    // Android 版 java.time 构件与之同包名冲突，必须删除。
    // 阶段 4：SaltUI 已由 shared Material3 复刻组件层替代，依赖删除
    // Kotlin
    // 生物识别已迁 shared androidMain（阶段 5），经 :shared 传递
    // 阶段 4：Markwon + vendor markdowntext 已由 shared 跨平台 Markdown 渲染替代，依赖删除


}
