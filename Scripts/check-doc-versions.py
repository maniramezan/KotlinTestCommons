#!/usr/bin/env python3
"""Fail when a version stated in the documentation differs from the build that it describes.

Release pins must match the release-please manifest, and the tested versions in the compatibility
table must match the version catalog and the Gradle wrapper.
"""

import argparse
import json
import re
import subprocess
import sys
import tomllib

RELEASE_VERSION = re.compile(r"[0-9]+\.[0-9]+\.[0-9]+")
MANIFEST = ".release-please-manifest.json"
PIN_PATTERNS = (
    re.compile(r"io\.github\.maniramezan\.testcommons:[a-z]+:(\d+\.\d+\.\d+)"),
    re.compile(r"testCommonsVersion\s*=\s*\"(\d+\.\d+\.\d+)\""),
    re.compile(r"-PtestCommonsVersion=(\d+\.\d+\.\d+)"),
    re.compile(r"The example pins `(\d+\.\d+\.\d+)`"),
)

COMPATIBILITY = "docs/compatibility.md"
CATALOG = "gradle/libs.versions.toml"
WRAPPER = "gradle/wrapper/gradle-wrapper.properties"
# Each compatibility-table component and the `[versions]` catalog key that holds its version.
CATALOG_COMPONENTS = {
    "Kotlin": "kotlin",
    "Android Gradle Plugin": "agp",
    "kotlinx.coroutines": "coroutines",
    "Compose Multiplatform": "compose",
    "AndroidX Compose test manifest": "androidxCompose",
    "JUnit 4": "junit4",
    "JUnit Jupiter": "junitJupiter",
}
WRAPPER_COMPONENT = "Gradle wrapper"
WRAPPER_DISTRIBUTION = re.compile(r"^distributionUrl=.*/gradle-([^/]+)-(?:bin|all)\.zip$", re.MULTILINE)
TABLE_ROW = re.compile(r"^\|([^|]+)\|([^|]+)\|$")


def find_pins(text):
    """Return (line number, version) for every documented version pin in the text."""
    pins = []
    for number, line in enumerate(text.splitlines(), start=1):
        for pattern in PIN_PATTERNS:
            pins.extend((number, match.group(1)) for match in pattern.finditer(line))
    return pins


def manifest_version(text):
    """Return the root package's bare-SemVer version from release-please manifest text.

    The release PR raises the manifest and the documented pins together, so they match on the PR,
    on `main` before the release is tagged, and after it.
    """
    version = json.loads(text).get(".")
    if not isinstance(version, str) or not RELEASE_VERSION.fullmatch(version):
        raise ValueError(f"{MANIFEST} must map \".\" to a bare SemVer version, found {version!r}")
    return version


def catalog_versions(text):
    """Return the `[versions]` table of a Gradle version catalog as a dict of strings."""
    versions = tomllib.loads(text).get("versions")
    if not isinstance(versions, dict):
        raise ValueError(f"{CATALOG} has no [versions] table")
    return {key: value for key, value in versions.items() if isinstance(value, str)}


def wrapper_version(text):
    """Return the Gradle version named by the wrapper properties' distribution URL."""
    match = WRAPPER_DISTRIBUTION.search(text)
    if match is None:
        raise ValueError(f"{WRAPPER} has no gradle-<version>-bin.zip or -all.zip distributionUrl")
    return match.group(1)


def table_versions(text):
    """Return {component: (line number, version)} for every two-column Markdown table row.

    Header and separator rows are included like any other row; callers look up the components they
    expect. The first row for a component wins.
    """
    rows = {}
    for number, line in enumerate(text.splitlines(), start=1):
        match = TABLE_ROW.match(line.strip())
        if match is None:
            continue
        component, version = match.group(1).strip(), match.group(2).strip()
        rows.setdefault(component, (number, version))
    return rows


def expected_tested_versions(catalog, gradle):
    """Return {component: version} for every compatibility-table row the build determines."""
    expected = {}
    for component, key in CATALOG_COMPONENTS.items():
        if key not in catalog:
            raise ValueError(f"{CATALOG} has no version named {key!r} for {component}")
        expected[component] = catalog[key]
    expected[WRAPPER_COMPONENT] = gradle
    return expected


def stale_tested_versions(table_text, expected):
    """Return a message for every expected compatibility-table row that is missing or differs."""
    rows = table_versions(table_text)
    problems = []
    for component, version in expected.items():
        if component not in rows:
            problems.append(f"{COMPATIBILITY}: no \"{component}\" row; expected {version}")
            continue
        number, documented = rows[component]
        if documented != version:
            problems.append(f"{COMPATIBILITY}:{number}: {component} is {documented}, expected {version}")
    return problems


def git_lines(*arguments):
    """Run git and return its non-empty output lines."""
    output = subprocess.run(
        ["git", *arguments], check=True, capture_output=True, text=True,
    ).stdout
    return [line for line in output.splitlines() if line]


def read(path):
    """Return a repository file's UTF-8 text."""
    with open(path, encoding="utf-8") as file:
        return file.read()


def check_release_pins(expected):
    """Print every documentation pin that differs from `expected` and return how many there are."""
    stale = 0
    for path in git_lines("ls-files", "*.md"):
        for number, version in find_pins(read(path)):
            if version != expected:
                print(f"{path}:{number}: pins {version}, expected {expected}", file=sys.stderr)
                stale += 1
    return stale


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--expected", help=f"version every pin must match; defaults to the {MANIFEST} version")
    args = parser.parse_args()
    expected = args.expected
    try:
        if expected is None:
            expected = manifest_version(read(MANIFEST))
        tested = expected_tested_versions(catalog_versions(read(CATALOG)), wrapper_version(read(WRAPPER)))
        compatibility = read(COMPATIBILITY)
    except (OSError, ValueError) as error:
        print(f"Cannot read the build versions: {error}", file=sys.stderr)
        return 1
    stale = check_release_pins(expected)
    problems = stale_tested_versions(compatibility, tested)
    for problem in problems:
        print(problem, file=sys.stderr)
    if stale or problems:
        return 1
    print(f"All documentation pins match {expected}, and {COMPATIBILITY} matches the catalog and wrapper.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
