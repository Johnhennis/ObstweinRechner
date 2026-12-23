package app.johnhennis.obstweinrechner.ui.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Keeps an edit pending in the ViewModel when its lazy list row leaves composition. */
internal class DebouncedEdits<T>(
    private val scope: CoroutineScope,
    private val idOf: (T) -> String
) {
    private data class Edit<T>(val value: T, val job: Job)

    private val edits = mutableMapOf<String, Edit<T>>()

    fun current(item: T): T = edits[idOf(item)]?.value ?: item

    fun submit(item: T, persist: suspend (T) -> Unit) {
        val id = idOf(item)
        cancel(id)
        val job = scope.launch {
            delay(500)
            edits.remove(id)
            persist(item)
        }
        edits[id] = Edit(item, job)
    }

    fun cancel(id: String) {
        edits.remove(id)?.job?.cancel()
    }

    fun cancelMatching(matches: (T) -> Boolean) {
        edits.values.filter { matches(it.value) }.forEach { cancel(idOf(it.value)) }
    }
}
