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
    // 阶段 2：Koin DI（sharedModule + desktopModule）
    implementation(libs.koin.core)
}

compose.desktop {
    application {
        mainClass = "com.ldlywt.note.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "IdeaMemo"
            packageVersion = "4.0.0"
            description = "Privacy-first lightweight card notes"
            vendor = "ldlywt"
            windows {
                menuGroup = "IdeaMemo"
            }
        }
    }
}
