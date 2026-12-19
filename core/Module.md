# Module core

Test helpers with no test-framework imports: spies and scripted fakes, a manual clock, async waits,
flow observation, layout geometry, automation IDs, and temporary files and fixtures. Add it to any test
source set; because it depends only on `kotlinx-coroutines-core`, exposed through `api`, it can also
ship in tools and apps.

Targets: Android, JVM, iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS, and Wasm
(`wasmJs`); JS and Wasm are tested on Node.js. `TemporaryDirectory`, `FixtureDirectory`, and
`SnapshotReferenceDirectory` use `java.io` and exist on JVM and Android only.
