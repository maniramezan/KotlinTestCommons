package io.github.maniramezan.testcommons.device

import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.IdlingResource
import org.junit.rules.ExternalResource

/**
 * Registers Espresso idling resources before each test and unregisters them afterward, whether the
 * test passed or failed.
 *
 * Only registrations the rule added are removed. A resource that was already registered, for example
 * by the app itself, stays registered after the test:
 *
 * ```kotlin
 * @get:Rule val idling = IdlingResourceRule(networkIdlingResource)
 * ```
 *
 * Espresso identifies resources by name and ignores one of two that share a name, so a clash fails
 * the test before anything is registered.
 *
 * Give this rule a lower `order` than a rule that launches an activity, so that Espresso waits for
 * the resources from the first interaction.
 *
 * @param resources The resources Espresso waits for during each test.
 * @throws IllegalStateException before a test when two different resources share a name, whether both
 *   were passed here or one is already registered.
 */
public class IdlingResourceRule(vararg resources: IdlingResource) : ExternalResource() {
    private val resources: List<IdlingResource> = resources.toList()
    private var added: List<IdlingResource> = emptyList()

    override fun before() {
        val registry = IdlingRegistry.getInstance()
        requireDistinctNames(registry.resources)
        added = resources.filter { registry.register(it) }
    }

    override fun after() {
        val registrations = added
        added = emptyList()
        registrations.forEach { IdlingRegistry.getInstance().unregister(it) }
    }

    private fun requireDistinctNames(registered: Collection<IdlingResource>) {
        val byName = registered.associateByTo(mutableMapOf()) { it.name }
        for (resource in resources) {
            check(byName.getOrPut(resource.name) { resource } == resource) {
                "Another idling resource is named '${resource.name}'"
            }
        }
    }
}
