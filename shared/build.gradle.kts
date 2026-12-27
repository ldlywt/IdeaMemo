plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    // 固定 JDK 17 工具链：不指定时 jvm() 会跟随 Gradle daemon 的 JDK（本机是 21）编译出
    // class 65 的字节码，而 desktopApp 用 jbr-17 运行/打包会报 UnsupportedClassVersionError。
    // Android 侧本来就是 Java 17，两端统一到 17。
    jvmToolchain(17)
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    jvm()

    sourceSets {
        // 阶段 2：jvmCommonMain 是 Android 与桌面共用的 JVM 代码
        // （WebDAV/S3/ZIP 导入导出、jsoup/zt-zip）。
        // 注意 jvmMain 只属于桌面 target、Android 看不到，
        // 所以两端共用的 JVM 代码放 jvmCommonMain 并同时挂到
        // androidMain 与 jvmMain 的 Kotlin 源目录；Java 源码统一放在
        // src/jvmMain/java（KMP JVM target 默认源目录），Android 侧在下方
        // 通过 android.sourceSets.main.java.srcDir 复用同一份。
        val jvmCommonKotlin = "src/jvmCommonMain/kotlin"
        androidMain {
            kotlin.srcDir(jvmCommonKotlin)
        }
        jvmMain {
            kotlin.srcDir(jvmCommonKotlin)
        }

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            // 资源与主题（阶段 3）：CMP Resources（strings/drawable 进
            // commonMain/composeResources）+ Material3（shared 主题映射）。
            // 用 api 暴露给 app/desktopApp：两端代码直接引用 Res 与
            // org.jetbrains.compose.resources 的 stringResource。
            api(compose.components.resources)
            api(compose.material3)
            // 组件层（阶段 4）：Material 图标（NoteCard 等语义色图标）、
            // Coil 3 KMP 图片加载、Markdown 跨平台渲染（mikepenz + Coil3 图片）。
            // api 暴露给 app/desktopApp：页面直接引用 coil3.compose.AsyncImage
            // 与 component.MarkdownText。
            api(compose.materialIconsExtended)
            api(libs.coil3.compose)
            api(libs.coil3.network.okhttp)
            implementation(libs.markdown.renderer)
            implementation(libs.markdown.renderer.m3)
            implementation(libs.markdown.renderer.coil3)
            // 数据层（阶段 1）：Room KMP + 序列化 + 协程
            api(libs.androidx.room.runtime.kmp)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.coroutines.core)
            // 业务层（阶段 2）：DataStore KMP 偏好、Ktor 客户端（AI）、Koin DI
            api(libs.androidx.datastore.preferences.core)
            api(libs.ktor.client.core)
            api(libs.koin.core)
            // 页面层（阶段 5）：导航图/ViewModel 进 shared，桌面与 Android 共用；
            // 日历换 KMP 版（kotlinx-datetime），ktor-server 供局域网分享两端共用。
            api(libs.androidx.navigation.compose.kmp)
            api(libs.androidx.lifecycle.viewmodel.compose)
            api(libs.androidx.lifecycle.runtime.compose.kmp)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.calendar.compose.multiplatform)
            api(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            // Ktor CIO 引擎（AI 仓库，Android/桌面同引擎）
            implementation(libs.ktor.client.cio)
            implementation(libs.okio)
            // jvmCommonMain 共用依赖（sardine / S3 / ZIP / HTML 导入）
            implementation(libs.okhttp)
            implementation(libs.simple.xml)
            implementation(libs.jsoup)
            implementation(libs.zt.zip)
            implementation(project(":shared-jvm-io"))
            // Android 专有：SAF 导入导出入口
            implementation(libs.androidx.documentfile)
            implementation(libs.androidx.annotation)
            // 页面平台 actual（阶段 5）：ActivityResult 选文件/拍照、FileProvider、
            // AppCompat 语言/夜模式、生物识别、局域网分享服务端
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.biometric)
            implementation(libs.androidx.biometric.ktx)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.ktor.client.cio)
            implementation(libs.okio)
            // jvmCommonMain 共用依赖（与 androidMain 同一份）
            implementation(libs.okhttp)
            implementation(libs.simple.xml)
            implementation(libs.jsoup)
            implementation(libs.zt.zip)
            implementation(project(":shared-jvm-io"))
            // 局域网分享服务端（桌面同样可当服务端）
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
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

// 阶段 3：CMP Resources 生成类固定为 public 且包名写死，
// app/desktopApp 以 com.ldlywt.note.shared.resources.* 引用 Res 及访问器。
compose.resources {
    publicResClass = true
    packageOfResClass = "com.ldlywt.note.shared.resources"
}
