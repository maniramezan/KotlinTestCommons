import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("testcommons.jvm-library")
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    explicitApi()

    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    api(libs.kotlinx.coroutines.test)
    // Each framework is supplied by the consumer: a JUnit 4 suite already has JUnit 4, a Jupiter suite
    // already has Jupiter, and neither loads the other's class.
    compileOnly(libs.junit4)
    compileOnly(libs.junit.jupiter.api)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit4)
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.vintage.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

coverage {
    minBound(100)
}
