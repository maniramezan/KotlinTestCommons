import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    id("testcommons.multiplatform-library")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}

kotlin {
    explicitApi()

    android {
        namespace = "io.github.maniramezan.testcommons.compose"
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    jvm {
        compilerOptions.jvmTarget = JvmTarget.JVM_17
    }
    iosArm64()
    iosSimulatorArm64()

    // `jvmShared` holds the JUnit 4 `ComposeTestRule` helpers, available on Android and desktop.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmShared") {
                withJvm()
                withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
            }
            // `skiko` holds the UI tests that run on both Skiko renderers: desktop and iOS.
            group("skiko") {
                withJvm()
                withIosArm64()
                withIosSimulatorArm64()
            }
        }
    }

    compilerOptions {
        allWarningsAsErrors.set(true)
        optIn.add("androidx.compose.ui.test.ExperimentalTestApi")
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(libs.compose.ui.test)
            api(libs.compose.runtime)
            api(libs.compose.ui)
        }
        named("jvmSharedMain").dependencies {
            api(libs.compose.ui.test.junit4)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.foundation)
        }
        named("skikoTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.foundation)
        }
        jvmTest.dependencies {
            // Desktop UI tests need a Skiko renderer for the host OS.
            implementation(compose.desktop.currentOs)
        }
        named("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.androidx.compose.ui.test.manifest)
            implementation(libs.androidx.activity.compose)
        }
    }
}

coverage {
    minBound(98)
}

tasks.withType<Test>().matching { it.name == "testAndroidHostTest" }.configureEach {
    // Robolectric needs hardware pixel copies for captureToImage(), and JDK internals opened on 17+.
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    jvmArgs(
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
    )
}
