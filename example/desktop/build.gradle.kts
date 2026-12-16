// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.kotlinMultiplatform)
    id("module.kotlin-jvm-toolchain")
    id("module.spotless")
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain by getting
        desktopMain.dependencies {
            implementation(projects.example.shared)
            implementation(compose.desktop.currentOs)
        }
        val desktopTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.jetbrains.compose.ui.test)
            }
        }
    }
}

// The frame benchmarks in desktopTest are slow, so they run only on request:
//   ./gradlew :example:desktop:desktopTest -Pbenchmark
//   ./gradlew :example:desktop:desktopTest -Pbenchmark -Pbenchmark.baseline=<an earlier summary.tsv>
// Results go to build/reports/benchmark/.
val benchmarkRequested = providers.gradleProperty("benchmark").isPresent
val benchmarkBaseline = providers.gradleProperty("benchmark.baseline").orElse("")
val benchmarkReportDir = layout.buildDirectory.dir("reports/benchmark")
tasks.named<Test>("desktopTest") {
    enabled = benchmarkRequested
    outputs.upToDateWhen { false }
    maxHeapSize = "2g"
    jvmArgs("-Xms2g", "-XX:+UseParallelGC")
    systemProperty("benchmark.reportDir", benchmarkReportDir.get().asFile.absolutePath)
    systemProperty("benchmark.baseline", benchmarkBaseline.get())
    testLogging {
        showStandardStreams = true
    }
}

compose.desktop {
    application {
        mainClass = "Main_desktopKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = BuildConfig.APPLICATION_NAME
            packageVersion = BuildConfig.APPLICATION_VERSION_NAME

            macOS.iconFile = project.file("resources/macos/icon.icns")
            linux.iconFile = project.file("resources/linux/icon.png")
            windows.iconFile = project.file("resources/windows/icon.ico")
        }
    }
}
