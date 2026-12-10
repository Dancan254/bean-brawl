@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.html.lowering)
}

description = "Browser bundle hydrating the arena and updating it from the match event stream"

kotlin {
    wasmJs {
        browser {
            commonWebpackConfig { outputFileName = "arena.js" }
        }
        binaries.executable()
    }

    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":ui-shared"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.html.core)
            implementation(libs.kotlinx.browser.common.subset)
        }
    }
}

val wasmJsBrowserDistribution = tasks.named("wasmJsBrowserDistribution")
val browserDistribution = configurations.consumable("browserDistribution")
artifacts {
    add(browserDistribution.name, layout.buildDirectory.dir("dist/wasmJs/productionExecutable")) {
        builtBy(wasmJsBrowserDistribution)
    }
}
