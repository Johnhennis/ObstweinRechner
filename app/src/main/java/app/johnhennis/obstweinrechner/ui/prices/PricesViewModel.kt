package app.johnhennis.obstweinrechner.ui.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.johnhennis.obstweinrechner.data.FruitPrice
import app.johnhennis.obstweinrechner.data.FruitPriceRepository
import app.johnhennis.obstweinrechner.ui.common.DebouncedEdits
import java.time.Year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PriceRow(
    val price: FruitPrice,
    val vorjahresPreis: Double? = null
)

data class YearGroup(
    val jahr: Int,
    val rows: List<PriceRow>
)

internal fun groupPricesWithPreviousYear(prices: List<FruitPrice>): List<YearGroup> {
    val latestPrices = HashMap<String, Double>()
    return prices.groupBy { it.jahr }.toSortedMap().map { (year, entries) ->
        val pricesThisYear = HashMap<String, Double>()
        val rows = entries.map { price ->
            val fruit = price.fruchtart.trim().lowercase()
            // Bei mehreren Einträgen desselben Jahres zählt der erste in der Datenreihenfolge.
            pricesThisYear.putIfAbsent(fruit, price.preis)
            PriceRow(price, latestPrices[fruit])
        }.sortedBy { it.price.fruchtart }
        latestPrices.putAll(pricesThisYear)
        YearGroup(year, rows)
    }.asReversed()
}

class PricesViewModel(
    private val repository: FruitPriceRepository
) : ViewModel() {

    private val edits = DebouncedEdits<FruitPrice>(viewModelScope) { it.id }

    val currentYear: Int = Year.now().value

    val yearGroups: StateFlow<List<YearGroup>> = repository.allPrices
        .map(::groupPricesWithPreviousYear)
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
        )

    val trashedByYear: StateFlow<List<YearGroup>> = repository.trashedPrices.map { prices ->
        prices.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, entries) -> YearGroup(jahr = jahr, rows = entries.sortedBy { it.fruchtart }.map { PriceRow(it) }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    fun addEntry(jahr: Int, fruchtart: String, datum: String, preis: Double, quelle: String) {
        viewModelScope.launch {
            repository.insert(FruitPrice(fruchtart = fruchtart, jahr = jahr, datum = datum, preis = preis, quelle = quelle))
        }
    }

    internal fun pendingEdit(price: FruitPrice): FruitPrice = edits.current(price)

    fun updateEntry(price: FruitPrice) {
        edits.submit(price, repository::update)
    }

    fun deleteEntry(price: FruitPrice) {
        edits.cancel(price.id)
        viewModelScope.launch { repository.moveToTrash(price) }
    }

    fun deleteYear(jahr: Int) {
        edits.cancelMatching { it.jahr == jahr }
        viewModelScope.launch { repository.moveYearToTrash(jahr) }
    }

    fun restoreEntry(price: FruitPrice) {
        viewModelScope.launch { repository.restore(price) }
    }

    fun deleteEntryPermanently(price: FruitPrice) {
        viewModelScope.launch { repository.deletePermanently(price) }
    }

    fun restoreYear(jahr: Int) {
        viewModelScope.launch { repository.restoreYear(jahr) }
    }

    fun deleteYearPermanently(jahr: Int) {
        viewModelScope.launch { repository.deleteYearPermanently(jahr) }
    }
}
