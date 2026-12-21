# Module junit

JUnit integration for JVM tests: `MainDispatcherRule` for JUnit 4 and `MainDispatcherExtension` for
JUnit Jupiter (tested with 6.x) install a test dispatcher as `Dispatchers.Main`. Add it to JVM and
Android unit tests.

It exposes `kotlinx-coroutines-test` through `api`. JUnit 4 and Jupiter are `compileOnly`: the test
suite supplies the framework it runs on, so a JUnit 4 project adds `junit:junit`, a Jupiter project adds
its own API, engine, and platform launcher, and neither loads the other framework's classes.
