plugins {
    // Android-only, but built as a KMP library so KGP's ABI validation covers it like the other modules.
    id("testcommons.multiplatform-library")
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}

kotlin {
    explicitApi()

    android {
        namespace = "io.github.maniramezan.testcommons.device"
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    compilerOptions {
        allWarningsAsErrors.set(true)
    }

    sourceSets {
        androidMain.dependencies {
            api(project(":core"))
            api(libs.androidx.test.core)
            api(libs.androidx.test.runner)
            api(libs.androidx.test.espresso.core)
            api(libs.androidx.test.uiautomator)
            // Unlike the `junit` artifact, this one keeps JUnit 4 as api: AndroidJUnitRunner runs every
            // instrumented test on it, androidx.test:runner already brings it, and the rules here extend it.
            api(libs.junit4)
        }
        named("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.robolectric)
        }
        named("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.androidx.test.ext.junit)
        }
    }
}

tasks.withType<Test>().matching { it.name == "testAndroidHostTest" }.configureEach {
    jvmArgs(
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
    )
}

coverage {
    // UiAutomator and Espresso code runs only on a device; the floor covers the pure logic
    // extracted into internal functions. Floors only go up.
    minBound(30)
}
