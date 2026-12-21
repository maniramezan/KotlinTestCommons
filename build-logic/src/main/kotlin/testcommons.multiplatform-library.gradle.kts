import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("testcommons.coverage")
}

kotlin {
    // `checkKotlinAbi` (part of `check`) fails when the public surface changes without
    // `./gradlew updateApi` updating the module's api/ directory.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    // Each module sets its own namespace and test components.
    android {
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        compilerOptions.jvmTarget = JvmTarget.JVM_17
    }
}
