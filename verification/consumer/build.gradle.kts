import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnRootEnvSpec

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.android.multiplatform.library) apply false
    alias(libs.plugins.ktlint)
}

val testCommonsVersion = providers.gradleProperty("testCommonsVersion")
    .orElse(providers.provider { error("Pass -PtestCommonsVersion=<exact version> to verify a release") })
    .get()
require(Regex("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[0-9A-Za-z.-]+)?").matches(testCommonsVersion)) {
    "testCommonsVersion must be an exact version"
}

val ktlintVersion = libs.versions.ktlint.get()

allprojects {
    group = "io.github.maniramezan.testcommons.verification"
    version = testCommonsVersion
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version = ktlintVersion
    }
}

// settings.gradle.kts declares the Node.js, Yarn, and Binaryen download repositories, so the
// Kotlin/JS and Kotlin/Wasm plugins must not add their own project repositories.
allprojects {
    plugins.withType<NodeJsPlugin> {
        the<NodeJsEnvSpec>().downloadBaseUrl.set(null as String?)
    }
    plugins.withType<WasmNodeJsPlugin> {
        the<WasmNodeJsEnvSpec>().downloadBaseUrl.set(null as String?)
    }
    plugins.withType<YarnPlugin> {
        the<YarnRootEnvSpec>().downloadBaseUrl.set(null as String?)
    }
    plugins.withType<WasmYarnPlugin> {
        the<WasmYarnRootEnvSpec>().downloadBaseUrl.set(null as String?)
    }
    plugins.withType<BinaryenPlugin> {
        the<BinaryenEnvSpec>().downloadBaseUrl.set(null as String?)
    }
}

tasks.register("verifyConsumer") {
    group = "verification"
    description = "Verifies Maven consumers on JVM and Android, and compiles the iOS, macOS, JS, and Wasm variants."
    dependsOn(
        ":multiplatform:jvmTest",
        ":multiplatform:testAndroidHostTest",
        ":multiplatform:compileAndroidMain",
        ":multiplatform:compileKotlinIosArm64",
        ":multiplatform:compileKotlinIosSimulatorArm64",
        ":multiplatform:compileKotlinMacosArm64",
        ":multiplatform:compileKotlinJs",
        ":multiplatform:compileKotlinWasmJs",
        ":junit4:test",
        ":jupiter:test",
        ":runtime:run",
        "ktlintCheck",
    )
    subprojects.forEach { dependsOn("${it.path}:ktlintCheck") }
}
