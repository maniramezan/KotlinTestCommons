package testcommons.buildlogic

import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import javax.inject.Inject

/**
 * Declares a module's coverage floor.
 *
 * @param kover the Kover extension of the module that receives the verification rule.
 */
abstract class CoverageExtension @Inject constructor(private val kover: KoverProjectExtension) {
    /**
     * Fails `koverVerify` when line coverage drops below [percent].
     *
     * @param percent the minimum covered percentage, from 0 to 100.
     */
    fun minBound(percent: Int) {
        kover.reports {
            verify {
                rule {
                    minBound(percent)
                }
            }
        }
    }
}
