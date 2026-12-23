package app.johnhennis.obstweinrechner.ui.sponsors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.johnhennis.obstweinrechner.data.FruitSponsor
import app.johnhennis.obstweinrechner.data.FruitSponsorRepository
import app.johnhennis.obstweinrechner.ui.common.DebouncedEdits
import java.time.Year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SponsorYearGroup(
    val jahr: Int,
    val sponsors: List<FruitSponsor>
)

class SponsorViewModel(
    private val repository: FruitSponsorRepository
) : ViewModel() {

    private val edits = DebouncedEdits<FruitSponsor>(viewModelScope) { it.id }

    val currentYear: Int = Year.now().value

    val yearGroups: StateFlow<List<SponsorYearGroup>> = repository.allSponsors.map { list ->
        list.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, items) -> SponsorYearGroup(jahr = jahr, sponsors = items.sortedBy { it.wer }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    val trashedByYear: StateFlow<List<SponsorYearGroup>> = repository.trashedSponsors.map { list ->
        list.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, items) -> SponsorYearGroup(jahr = jahr, sponsors = items.sortedBy { it.wer }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    fun addSponsor(jahr: Int, wer: String, sorte: String) {
        viewModelScope.launch { repository.insert(FruitSponsor(jahr = jahr, wer = wer, sorte = sorte)) }
    }

    internal fun pendingEdit(sponsor: FruitSponsor): FruitSponsor = edits.current(sponsor)

    fun editSponsor(sponsor: FruitSponsor) {
        edits.submit(sponsor, repository::update)
    }

    fun updateSponsor(sponsor: FruitSponsor) {
        edits.cancel(sponsor.id)
        viewModelScope.launch { repository.update(sponsor) }
    }

    fun deleteSponsor(sponsor: FruitSponsor) {
        edits.cancel(sponsor.id)
        viewModelScope.launch { repository.moveToTrash(sponsor) }
    }

    fun deleteYear(jahr: Int) {
        edits.cancelMatching { it.jahr == jahr }
        viewModelScope.launch { repository.moveYearToTrash(jahr) }
    }

    fun restoreSponsor(sponsor: FruitSponsor) {
        viewModelScope.launch { repository.restore(sponsor) }
    }

    fun deleteSponsorPermanently(sponsor: FruitSponsor) {
        viewModelScope.launch { repository.deletePermanently(sponsor) }
    }

    fun restoreYear(jahr: Int) {
        viewModelScope.launch { repository.restoreYear(jahr) }
    }

    fun deleteYearPermanently(jahr: Int) {
        viewModelScope.launch { repository.deleteYearPermanently(jahr) }
    }
}
