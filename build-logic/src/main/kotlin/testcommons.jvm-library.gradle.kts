import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("testcommons.coverage")
}

kotlin {
    // `checkKotlinAbi` (part of `check`) fails when the public surface changes without
    // `./gradlew updateApi` updating the module's api/ directory.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}
