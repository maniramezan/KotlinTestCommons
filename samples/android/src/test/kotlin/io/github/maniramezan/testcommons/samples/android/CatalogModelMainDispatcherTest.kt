package io.github.maniramezan.testcommons.samples.android

import io.github.maniramezan.testcommons.ScriptedResponder
import io.github.maniramezan.testcommons.coroutines.runTestWithMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Test
import kotlin.test.assertEquals

// Uses the `coroutines` artifact instead of a JUnit rule, as shared `commonTest` code does; there,
// `@Test` comes from kotlin.test.
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CatalogModelMainDispatcherTest {
    @Test
    fun loadsLessonsLaunchedOnTheMainDispatcher() = runTestWithMain {
        val responses = ScriptedResponder<Unit, List<String>>(listOf(Result.success(listOf("Lesson 1"))))
        val model = CatalogModel { responses.respond(Unit) }
        launch(Dispatchers.Main) { model.load() }
        advanceUntilIdle()
        assertEquals(CatalogState(isLoading = false, lessons = listOf("Lesson 1")), model.state.value)
        assertEquals(1, responses.callCount)
    }
}
