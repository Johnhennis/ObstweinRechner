package app.johnhennis.obstweinrechner.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.johnhennis.obstweinrechner.data.StockItem
import app.johnhennis.obstweinrechner.data.StockItemRepository
import app.johnhennis.obstweinrechner.ui.common.DebouncedEdits
import java.time.Year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StockYearGroup(
    val jahr: Int,
    val items: List<StockItem>
)

class StockViewModel(
    private val repository: StockItemRepository
) : ViewModel() {

    private val edits = DebouncedEdits<StockItem>(viewModelScope) { it.id }

    val currentYear: Int = Year.now().value

    val yearGroups: StateFlow<List<StockYearGroup>> = repository.allItems.map { items ->
        items.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, list) -> StockYearGroup(jahr = jahr, items = list.sortedBy { it.art }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    val trashedByYear: StateFlow<List<StockYearGroup>> = repository.trashedItems.map { items ->
        items.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, list) -> StockYearGroup(jahr = jahr, items = list.sortedBy { it.art }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    fun addItem(jahr: Int, art: String, quelle: String, bestandVorjahr: String, bedarf: String, rest: String) {
        viewModelScope.launch {
            repository.insert(
                StockItem(jahr = jahr, art = art, quelle = quelle, bestandVorjahr = bestandVorjahr, bedarf = bedarf, rest = rest)
            )
        }
    }

    internal fun pendingEdit(item: StockItem): StockItem = edits.current(item)

    fun updateItem(item: StockItem) {
        edits.submit(item, repository::update)
    }

    fun deleteItem(item: StockItem) {
        edits.cancel(item.id)
        viewModelScope.launch { repository.moveToTrash(item) }
    }

    fun deleteYear(jahr: Int) {
        edits.cancelMatching { it.jahr == jahr }
        viewModelScope.launch { repository.moveYearToTrash(jahr) }
    }

    fun restoreItem(item: StockItem) {
        viewModelScope.launch { repository.restore(item) }
    }

    fun deleteItemPermanently(item: StockItem) {
        viewModelScope.launch { repository.deletePermanently(item) }
    }

    fun restoreYear(jahr: Int) {
        viewModelScope.launch { repository.restoreYear(jahr) }
    }

    fun deleteYearPermanently(jahr: Int) {
        viewModelScope.launch { repository.deleteYearPermanently(jahr) }
    }

    fun createNextYear(onResult: (Boolean, String) -> Unit) {
        val latest = yearGroups.value.maxOfOrNull { it.jahr }
        if (latest == null) {
            onResult(false, "Keine Positionen vorhanden, aus denen ein neues Jahr abgeleitet werden könnte.")
            return
        }
        val nextYear = latest + 1
        viewModelScope.launch {
            if (repository.yearExists(nextYear)) {
                onResult(false, "Jahr $nextYear existiert bereits.")
                return@launch
            }
            val count = repository.createNextYear(latest, nextYear)
            onResult(true, "Jahr $nextYear angelegt mit $count Positionen aus $latest.")
        }
    }
}
