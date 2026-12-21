import testcommons.buildlogic.CoverageExtension

plugins {
    id("org.jetbrains.kotlinx.kover")
}

// Each module sets its own floor with `coverage { minBound(...) }`.
extensions.create<CoverageExtension>("coverage", kover)
