plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    // Resolves Kover through its plugin marker, so the catalog's plugin entry stays the only pin.
    implementation(
        libs.plugins.kover.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" },
    )
}
