import importlib.util
from pathlib import Path
import unittest

SPEC = importlib.util.spec_from_file_location(
    "check_doc_versions", Path(__file__).parents[1] / "check-doc-versions.py",
)
CHECK = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK)


class FindPinsTest(unittest.TestCase):
    def test_finds_a_maven_coordinate(self):
        text = "dependencies {\n    testImplementation(\"io.github.maniramezan.testcommons:core:1.2.3\")\n}"
        self.assertEqual(CHECK.find_pins(text), [(2, "1.2.3")])

    def test_finds_a_version_property(self):
        text = "# Guide\n\nval testCommonsVersion = \"4.5.6\""
        self.assertEqual(CHECK.find_pins(text), [(3, "4.5.6")])

    def test_finds_a_gradle_property(self):
        text = "./gradlew verifyConsumer -PtestCommonsVersion=7.8.9 --refresh-dependencies"
        self.assertEqual(CHECK.find_pins(text), [(1, "7.8.9")])

    def test_finds_the_example_sentence(self):
        text = "Intro\nThe example pins `0.3.0`. Use a specific release."
        self.assertEqual(CHECK.find_pins(text), [(2, "0.3.0")])

    def test_ignores_notation_examples(self):
        self.assertEqual(CHECK.find_pins("Tags are bare SemVer (`0.1.0`), never `v0.1.0`."), [])


class ManifestVersionTest(unittest.TestCase):
    def test_reads_the_root_package_version(self):
        self.assertEqual(CHECK.manifest_version('{\n  ".": "0.3.0"\n}\n'), "0.3.0")

    def test_rejects_a_missing_root_package(self):
        with self.assertRaises(ValueError):
            CHECK.manifest_version('{"core": "0.3.0"}')

    def test_rejects_a_prefixed_or_prerelease_version(self):
        for version in ("v0.3.0", "0.3.0-rc1"):
            with self.subTest(version=version), self.assertRaises(ValueError):
                CHECK.manifest_version(f'{{".": "{version}"}}')


CATALOG = """
[versions]
agp = "9.5.3"
kotlin = "2.5.0"
# Compose Multiplatform.
compose = "1.13.0"
androidxCompose = "1.13.0"
coroutines = "1.11.0"
junit4 = "4.13.2"
junitJupiter = "6.1.3"

[libraries]
kotlin-test = { module = "org.jetbrains.kotlin:kotlin-test", version.ref = "kotlin" }
"""

COMPATIBILITY = """# Compatibility

| Component | Tested version |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle wrapper | 9.9.3 |
| kotlinx.coroutines | 1.11.0 |
| Compose Multiplatform | 1.13.0 |
| AndroidX Compose test manifest | 1.13.0 |
| JUnit 4 | 4.13.2 |
| JUnit Jupiter | 6.1.3 |
| Android instrumented-test emulator | API 26, 33, 35 |

| Artifact/target | Producer | Consumer |
|---|---|---|
| Kotlin | 1.0.0 | ignored, three columns |
"""


class CatalogVersionsTest(unittest.TestCase):
    def test_reads_the_versions_table(self):
        versions = CHECK.catalog_versions(CATALOG)
        self.assertEqual(versions["agp"], "9.5.3")
        self.assertEqual(versions["junitJupiter"], "6.1.3")
        self.assertNotIn("kotlin-test", versions)

    def test_rejects_a_catalog_without_versions(self):
        with self.assertRaises(ValueError):
            CHECK.catalog_versions('[libraries]\njunit4 = "junit:junit:4.13.2"\n')


class WrapperVersionTest(unittest.TestCase):
    def test_reads_the_distribution_version(self):
        text = (
            "distributionBase=GRADLE_USER_HOME\n"
            "distributionUrl=https\\://services.gradle.org/distributions/gradle-9.9.3-bin.zip\n"
            "zipStorePath=wrapper/dists\n"
        )
        self.assertEqual(CHECK.wrapper_version(text), "9.9.3")

    def test_reads_an_all_distribution(self):
        text = "distributionUrl=https\\://services.gradle.org/distributions/gradle-10.0-rc-1-all.zip\n"
        self.assertEqual(CHECK.wrapper_version(text), "10.0-rc-1")

    def test_rejects_properties_without_a_distribution(self):
        with self.assertRaises(ValueError):
            CHECK.wrapper_version("distributionBase=GRADLE_USER_HOME\n")


class TableVersionsTest(unittest.TestCase):
    def test_reads_two_column_rows_with_line_numbers(self):
        rows = CHECK.table_versions(COMPATIBILITY)
        self.assertEqual(rows["Kotlin"], (5, "2.5.0"))
        self.assertEqual(rows["Gradle wrapper"], (7, "9.9.3"))
        self.assertEqual(rows["Android instrumented-test emulator"], (13, "API 26, 33, 35"))

    def test_ignores_rows_with_more_columns(self):
        self.assertNotIn("Artifact/target", CHECK.table_versions(COMPATIBILITY))


class StaleTestedVersionsTest(unittest.TestCase):
    def expected(self, gradle="9.9.3"):
        return CHECK.expected_tested_versions(CHECK.catalog_versions(CATALOG), gradle)

    def test_accepts_a_matching_table(self):
        self.assertEqual(CHECK.stale_tested_versions(COMPATIBILITY, self.expected()), [])

    def test_reports_a_catalog_version_that_moved(self):
        text = COMPATIBILITY.replace("| Android Gradle Plugin | 9.5.3 |", "| Android Gradle Plugin | 9.4.1 |")
        self.assertEqual(
            CHECK.stale_tested_versions(text, self.expected()),
            ["docs/compatibility.md:6: Android Gradle Plugin is 9.4.1, expected 9.5.3"],
        )

    def test_reports_a_wrapper_version_that_moved(self):
        self.assertEqual(
            CHECK.stale_tested_versions(COMPATIBILITY, self.expected(gradle="9.9.4")),
            ["docs/compatibility.md:7: Gradle wrapper is 9.9.3, expected 9.9.4"],
        )

    def test_reports_a_missing_row(self):
        text = COMPATIBILITY.replace("| JUnit 4 | 4.13.2 |\n", "")
        self.assertEqual(
            CHECK.stale_tested_versions(text, self.expected()),
            ['docs/compatibility.md: no "JUnit 4" row; expected 4.13.2'],
        )

    def test_rejects_a_catalog_missing_a_component(self):
        with self.assertRaises(ValueError):
            CHECK.expected_tested_versions({"kotlin": "2.5.0"}, "9.9.3")


if __name__ == "__main__":
    unittest.main()
