import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.jetbrains.compose)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.kotlinx.coroutines.core)
    // 桌面 JVM 的 Dispatchers.Main 实现（Swing），与 coroutines-core 同版本
    implementation(libs.kotlinx.coroutines.swing)
    // 阶段 2：Koin DI（sharedModule + desktopModule）
    implementation(libs.koin.core)
}

compose.desktop {
    application {
        mainClass = "com.ldlywt.note.desktop.MainKt"
        // 中文 Windows 默认编码为 GBK，强制 UTF-8 避免导入/导出 .md、ZIP 内文件名与日志乱码。
        // application.jvmArgs 同时作用于 :desktopApp:run 与打包后的启动器。
        jvmArgs += listOf(
            "-Dfile.encoding=UTF-8",
            "-Dsun.stdout.encoding=UTF-8",
            "-Dsun.stderr.encoding=UTF-8",
        )
        // jpackage 需要自带 jpackage.exe 与 jmods 的完整 JDK；
        // Android Studio 自带 JBR 21 没有 jpackage，优先用 ~/.jdks 下的 JBR 17 打包。
        val jpackageJdk = file("${System.getProperty("user.home")}/.jdks/jbr-17.0.14")
        if (jpackageJdk.resolve("bin/jpackage.exe").exists()) {
            javaHome = jpackageJdk.absolutePath
        }
        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "IdeaMemo"
            // 与 Android app/build.gradle.kts 的 versionName 保持一致，发版时两处一起改。
            // MSI 版本号必须是 x.y.z 数字格式。
            packageVersion = "4.0.0"
            description = "Privacy-first lightweight card notes"
            copyright = "Copyright (c) ldlywt"
            vendor = "ldlywt"
            licenseFile.set(rootProject.file("LICENSE"))
            windows {
                // 图标由 Android launcher 生成，见 desktopApp/icons/generate_icons.py
                iconFile.set(project.file("icons/icon.ico"))
                // 开始菜单分组 + 桌面快捷方式
                menuGroup = "IdeaMemo"
                shortcut = true
                // 免管理员权限的按用户安装（装到 %LOCALAPPDATA%），数据在 %APPDATA%\IdeaMemo
                perUserInstall = true
                dirChooser = true
                // MSI 升级标识：固定不变，新版本靠它识别为升级而非并行安装，切勿修改
                upgradeUuid = "c34f626c-b760-441e-8c7a-a3c39f617ae5"
            }
            linux {
                // 预留：当前只打 Windows 包，将来加 TargetFormat.Deb/Rpm 时直接可用
                iconFile.set(project.file("icons/icon.png"))
            }
        }
    }
}
