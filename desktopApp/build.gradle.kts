import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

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
        if (jpackageJdk.resolve("bin/jpackage.exe").exists() ||
            jpackageJdk.resolve("bin/jpackage").exists()
        ) {
            javaHome = jpackageJdk.absolutePath
        }
        nativeDistributions {
            // DataStore/protobuf 反射使用 sun.misc.Unsafe，需要 jdk.unsupported 模块
            modules("jdk.unsupported")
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

// jpackage 生成的 EXE 安装程序会在系统 %TEMP% 下解压临时文件；
// 某些 Windows 安全软件会拦截该目录写入，导致双击安装包报
// "createTempFile(, .tmp, ...) failed"。
// 打包完成后把真实安装包附加到轻量启动器末尾，生成单个自包含 EXE：
// 启动时解包到自身所在目录，并把 TMP/TEMP 指向该目录，绕过被拦截的系统 TEMP。
tasks.matching { it.name == "packageExe" }.configureEach {
    // 注意：doFirst/doLast 内只使用 Task 自身属性与 JDK API，
    // 不捕获构建脚本对象，以兼容 Gradle configuration cache。
    doFirst {
        val exeDir = (this as org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask)
            .destinationDir.get().asFile
        exeDir.listFiles { f ->
            f.isFile && f.name.startsWith("IdeaMemo-") &&
                (f.extension == "exe" || f.name.endsWith(".payload"))
        }?.forEach { it.delete() }
        File(exeDir, "installer").deleteRecursively()
    }

    doLast {
        val task = this as org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
        val exeDir = task.destinationDir.get().asFile
        val installer = exeDir
            .listFiles { f -> f.isFile && f.name.startsWith("IdeaMemo-") && f.extension == "exe" }
            ?.maxByOrNull { it.lastModified() }
            ?: error("找不到 jpackage 生成的 EXE 安装包：${exeDir.absolutePath}")
        // exeDir = <project>/desktopApp/build/compose/binaries/main/exe
        val desktopAppDir = exeDir.parentFile.parentFile.parentFile.parentFile.parentFile
        val launcherSource = File(desktopAppDir, "launcher/Launcher.cs")
        val launcherBinary = File(desktopAppDir, "launcher/IdeaMemoLauncher.exe")
        val cscExe = File(System.getenv("WINDIR") ?: "C:\\Windows",
            "Microsoft.NET/Framework64/v4.0.30319/csc.exe")
        if (!launcherBinary.exists() || launcherBinary.lastModified() < launcherSource.lastModified()) {
            check(cscExe.exists()) { "找不到 C# 编译器：$cscExe" }
            val cmd = listOf(
                cscExe.absolutePath, "/nologo", "/target:winexe",
                "/r:System.Windows.Forms.dll",
                "/out:${launcherBinary.absolutePath}",
                launcherSource.absolutePath
            )
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val output = proc.inputStream.bufferedReader().readText()
            check(proc.waitFor() == 0) { "编译启动器失败：$output" }
        }
        val payloadTemp = File(exeDir, installer.name + ".payload")
        payloadTemp.delete()
        check(installer.renameTo(payloadTemp)) { "移动安装包失败：${payloadTemp.absolutePath}" }
        val finalExe = File(exeDir, installer.name)
        launcherBinary.copyTo(finalExe, overwrite = true)
        FileOutputStream(finalExe, true).use { out ->
            payloadTemp.inputStream().use { it.copyTo(out) }
            out.write(ByteBuffer.allocate(8)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putLong(payloadTemp.length()).array())
        }
        payloadTemp.delete()
        File(exeDir, "installer").deleteRecursively()
        logger.lifecycle("自包含安装包（已内置 TEMP 修复）：${finalExe.absolutePath}")
    }
}
