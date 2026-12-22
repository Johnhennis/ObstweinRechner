package app.johnhennis.obstweinrechner.ui.winestock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.johnhennis.obstweinrechner.data.WineStockItem
import app.johnhennis.obstweinrechner.data.WineStockItemRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Year

data class WineStockYearGroup(
    val jahr: Int,
    val items: List<WineStockItem>,
    val sollSumme: Double,
    val aktuelleSumme: Double,
    // Anzahl Sorten mit aktuellem Bestand > 0 - also Soll-Anzahl (items.size)
    // minus die Sorten, bei denen "Ist" auf 0 steht.
    val vorhandenAnzahl: Int
)

class WineStockViewModel(
    private val repository: WineStockItemRepository
) : ViewModel() {

    private data class PendingEdit(val item: WineStockItem, val job: Job)

    private val pendingEdits = mutableMapOf<String, PendingEdit>()

    val currentYear: Int = Year.now().value

    private fun toGroups(items: List<WineStockItem>): List<WineStockYearGroup> =
        items.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, list) ->
                val sorted = list.sortedBy { it.sorte }
                WineStockYearGroup(
                    jahr = jahr,
                    items = sorted,
                    sollSumme = sorted.sumOf { it.sollmenge },
                    aktuelleSumme = sorted.sumOf { it.aktuelleMenge },
                    vorhandenAnzahl = sorted.count { it.aktuelleMenge > 0.0 }
                )
            }

    val yearGroups: StateFlow<List<WineStockYearGroup>> = repository.allItems
        .map(::toGroups)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedByYear: StateFlow<List<WineStockYearGroup>> = repository.trashedItems
        .map(::toGroups)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addItem(jahr: Int, sorte: String, sollmenge: Double, aktuelleMenge: Double) {
        viewModelScope.launch {
            repository.insert(WineStockItem(jahr = jahr, sorte = sorte, sollmenge = sollmenge, aktuelleMenge = aktuelleMenge))
        }
    }

    internal fun pendingEdit(item: WineStockItem): WineStockItem =
        pendingEdits[item.id]?.item ?: item

    fun updateItem(item: WineStockItem) {
        pendingEdits.remove(item.id)?.job?.cancel()
        // Die Eingabepause läuft auch dann weiter, wenn die Zeile aus dem sichtbaren Bereich scrollt.
        val job = viewModelScope.launch {
            delay(500)
            pendingEdits.remove(item.id)
            repository.update(item)
        }
        pendingEdits[item.id] = PendingEdit(item, job)
    }

    fun deleteItem(item: WineStockItem) {
        pendingEdits.remove(item.id)?.job?.cancel()
        viewModelScope.launch { repository.moveToTrash(item) }
    }

    fun deleteYear(jahr: Int) {
        val affected = pendingEdits.values.filter { it.item.jahr == jahr }
        affected.forEach {
            pendingEdits.remove(it.item.id)
            it.job.cancel()
        }
        viewModelScope.launch { repository.moveYearToTrash(jahr) }
    }

    fun restoreItem(item: WineStockItem) {
        viewModelScope.launch { repository.restore(item) }
    }

    fun deleteItemPermanently(item: WineStockItem) {
        viewModelScope.launch { repository.deletePermanently(item) }
    }

    fun restoreYear(jahr: Int) {
        viewModelScope.launch { repository.restoreYear(jahr) }
    }

    fun deleteYearPermanently(jahr: Int) {
        viewModelScope.launch { repository.deleteYearPermanently(jahr) }
    }
}
