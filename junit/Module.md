# Module junit

JUnit integration for JVM tests: `MainDispatcherRule` for JUnit 4 and `MainDispatcherExtension` for
JUnit Jupiter (tested with 6.x) install a test dispatcher as `Dispatchers.Main`. Add it to JVM and
Android unit tests.

It exposes JUnit 4 and `kotlinx-coroutines-test` through `api`. Jupiter is `compileOnly`, so a Jupiter
project supplies its own API, engine, and platform launcher, and a JUnit 4 project never loads Jupiter.
