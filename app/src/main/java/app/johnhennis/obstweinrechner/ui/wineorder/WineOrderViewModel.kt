package app.johnhennis.obstweinrechner.ui.wineorder

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.johnhennis.obstweinrechner.data.WineOrder
import app.johnhennis.obstweinrechner.data.WineOrderItem
import app.johnhennis.obstweinrechner.data.WineOrderRepository
import app.johnhennis.obstweinrechner.notifications.cancelAllPossibleReminders
import app.johnhennis.obstweinrechner.notifications.scheduleReminders
import app.johnhennis.obstweinrechner.ui.common.DebouncedEdits
import java.time.Year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

data class WineOrderYearGroup(
    val jahr: Int,
    val orders: List<WineOrder>
)

class WineOrderViewModel(
    private val repository: WineOrderRepository
) : ViewModel() {

    private val edits = DebouncedEdits<WineOrder>(viewModelScope) { it.id }

    val currentYear: Int = Year.now().value

    val yearGroups: StateFlow<List<WineOrderYearGroup>> = repository.allOrders.map { orders ->
        orders.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, list) -> WineOrderYearGroup(jahr = jahr, orders = list.sortedBy { it.wer }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    val trashedByYear: StateFlow<List<WineOrderYearGroup>> = repository.trashedOrders.map { orders ->
        orders.groupBy { it.jahr }
            .toSortedMap(compareByDescending { it })
            .map { (jahr, list) -> WineOrderYearGroup(jahr = jahr, orders = list.sortedBy { it.wer }) }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList()
    )

    fun addOrder(
        context: Context, jahr: Int, wer: String, positionen: List<WineOrderItem>,
        wannZeitpunkt: String, erinnerungenStunden: List<Int>
    ) {
        viewModelScope.launch {
            val order = WineOrder(
                jahr = jahr, wer = wer, positionen = positionen,
                wannZeitpunkt = wannZeitpunkt, erinnerungenStunden = erinnerungenStunden
            )
            val id = repository.insert(order)
            scheduleReminders(context, order.copy(id = id))
        }
    }

    internal fun pendingEdit(order: WineOrder): WineOrder = edits.current(order)

    fun editOrder(context: Context, order: WineOrder) {
        val appContext = context.applicationContext
        edits.submit(order) { updated ->
            repository.update(updated)
            scheduleReminders(appContext, updated)
        }
    }

    fun updateOrder(context: Context, order: WineOrder) {
        edits.cancel(order.id)
        viewModelScope.launch {
            repository.update(order)
            scheduleReminders(context, order)
        }
    }

    fun deleteOrder(context: Context, order: WineOrder) {
        edits.cancel(order.id)
        viewModelScope.launch {
            cancelAllPossibleReminders(context, order.id)
            repository.moveToTrash(order)
        }
    }

    fun deleteYear(context: Context, jahr: Int) {
        edits.cancelMatching { it.jahr == jahr }
        viewModelScope.launch {
            yearGroups.value.find { it.jahr == jahr }?.orders?.forEach { cancelAllPossibleReminders(context, it.id) }
            repository.moveYearToTrash(jahr)
        }
    }

    fun restoreOrder(context: Context, order: WineOrder) {
        viewModelScope.launch {
            repository.restore(order)
            scheduleReminders(context, order)
        }
    }

    fun deleteOrderPermanently(context: Context, order: WineOrder) {
        viewModelScope.launch {
            cancelAllPossibleReminders(context, order.id)
            repository.deletePermanently(order)
        }
    }

    fun restoreYear(context: Context, jahr: Int) {
        viewModelScope.launch {
            repository.restoreYear(jahr)
            trashedByYear.value.find { it.jahr == jahr }?.orders?.forEach { scheduleReminders(context, it) }
        }
    }

    fun deleteYearPermanently(context: Context, jahr: Int) {
        viewModelScope.launch {
            trashedByYear.value.find { it.jahr == jahr }?.orders?.forEach { cancelAllPossibleReminders(context, it.id) }
            repository.deleteYearPermanently(jahr)
        }
    }

    suspend fun rescheduleAllPending(context: Context) {
        for (group in yearGroups.value) {
            for (order in group.orders) {
                scheduleReminders(context, order)
                // Die nächste Bestellung erst nach anderen UI-Ereignissen bearbeiten.
                // Ein neuer Datenstand kann diesen Durchlauf hier abbrechen.
                yield()
            }
        }
    }
}
