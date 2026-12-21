package app.johnhennis.obstweinrechner.ui.winestock

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.WineStockItem
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.TableField
import app.johnhennis.obstweinrechner.ui.common.TableRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TABLE_WIDTH = 296.dp
private val DELETE_WIDTH = 48.dp

private fun fmtWhole(v: Double): String = v.toLong().toString()
private fun formatFieldValue(v: Double): String = v.toLong().toString()

private sealed class WineStockListEntry {
    data class YearHeader(val group: WineStockYearGroup) : WineStockListEntry()
    data class Row(val item: WineStockItem) : WineStockListEntry()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WineStockScreen(
    factory: AppViewModelFactory,
    onOpenMenu: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val viewModel: WineStockViewModel = viewModel(factory = factory)
    val yearGroups by viewModel.yearGroups.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteYear by remember { mutableStateOf<Int?>(null) }
    var confirmDeleteItem by remember { mutableStateOf<WineStockItem?>(null) }
    var expandedYear by rememberSaveable { mutableStateOf<Int?>(null) }

    val flatList = remember(yearGroups, expandedYear) {
        buildList {
            yearGroups.forEach { group ->
                add(WineStockListEntry.YearHeader(group))
                if (group.jahr == expandedYear) {
                    group.items.forEach { add(WineStockListEntry.Row(it)) }
                }
            }
        }
    }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val tableScroll = rememberScrollState()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Weinbestand",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Position hinzufügen")
                    }
                    IconButton(onClick = onOpenTrash) {
                        Icon(Icons.Filled.Delete, contentDescription = "Papierkorb öffnen")
                    }
                }
            )
        }
    ) { padding ->
        if (yearGroups.isEmpty()) {
            Column(modifier = Modifier.padding(padding).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("Noch keine Positionen erfasst. Oben rechts mit + eine neue Position hinzufügen.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(padding).padding(horizontal = 12.dp).fillMaxWidth().imePadding(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                itemsIndexed(
                    flatList,
                    key = { _, entry ->
                        when (entry) {
                            is WineStockListEntry.YearHeader -> "header_${entry.group.jahr}"
                            is WineStockListEntry.Row -> entry.item.id
                        }
                    }
                ) { index, entry ->
                    when (entry) {
                        is WineStockListEntry.YearHeader -> {
                            val isExpanded = entry.group.jahr == expandedYear
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedYear = if (isExpanded) null else entry.group.jahr }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null
                                        )
                                        Text(
                                            "${entry.group.jahr} (${entry.group.items.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { confirmDeleteYear = entry.group.jahr }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Jahr ${entry.group.jahr} in den Papierkorb", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    "Soll: ${fmtWhole(entry.group.sollSumme)} L    Ist: ${fmtWhole(entry.group.aktuelleSumme)} L",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                if (isExpanded) {
                                    TableRow(tableScroll, TABLE_WIDTH, header = true) {
                                        ColumnLabel(
                                            "Sorte (${entry.group.items.size}) – ${entry.group.vorhandenAnzahl} vorhanden",
                                            Modifier.weight(1.5f)
                                        )
                                        ColumnLabel("Soll (L)", Modifier.width(68.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)))
                                        ColumnLabel("Ist (L)", Modifier.width(68.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)))
                                        Spacer(Modifier.width(DELETE_WIDTH))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                        is WineStockListEntry.Row -> {
                            WineStockRow(
                                tableScroll = tableScroll,
                                item = entry.item,
                                onUpdate = { viewModel.updateItem(it) },
                                onDelete = { confirmDeleteItem = entry.item },
                                onFocusGained = {
                                    coroutineScope.launch { listState.animateScrollToItem(index) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddWineStockDialog(
            factory = factory,
            defaultYear = viewModel.currentYear,
            onDismiss = { showAdd = false },
            onAdd = { jahr, sorte, soll, aktuell ->
                viewModel.addItem(jahr, sorte, soll, aktuell)
                expandedYear = jahr
                showAdd = false
            }
        )
    }

    confirmDeleteYear?.let { jahr ->
        AlertDialog(
            onDismissRequest = { confirmDeleteYear = null },
            title = { ScaledContent(factory) { Text("Jahr $jahr in den Papierkorb?") } },
            text = { ScaledContent(factory) { Text("Alle Positionen aus $jahr wandern in den Papierkorb und können dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteYear(jahr); confirmDeleteYear = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteYear = null }) { Text("Abbrechen") } } }
        )
    }

    confirmDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDeleteItem = null },
            title = { ScaledContent(factory) { Text("In den Papierkorb verschieben?") } },
            text = { ScaledContent(factory) { Text("\"${item.sorte}\" wandert in den Papierkorb und kann dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteItem(item); confirmDeleteItem = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteItem = null }) { Text("Abbrechen") } } }
        )
    }
}

@Composable
private fun ColumnLabel(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 6.dp)
    )
}

@Composable
private fun WineStockRow(
    tableScroll: ScrollState,
    item: WineStockItem,
    onUpdate: (WineStockItem) -> Unit,
    onDelete: () -> Unit,
    onFocusGained: () -> Unit
) {
    var sorte by remember(item.id) { mutableStateOf(item.sorte) }
    var sollText by remember(item.id) { mutableStateOf(formatFieldValue(item.sollmenge)) }
    var aktuellText by remember(item.id) { mutableStateOf(formatFieldValue(item.aktuelleMenge)) }
    var userEdited by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(sorte, sollText, aktuellText) {
        if (userEdited) {
            delay(500)
            onUpdate(
                item.copy(
                    sorte = sorte,
                    sollmenge = sollText.toIntOrNull()?.toDouble() ?: item.sollmenge,
                    aktuelleMenge = aktuellText.toIntOrNull()?.toDouble() ?: item.aktuelleMenge
                )
            )
        }
    }

    Column {
        TableRow(tableScroll, TABLE_WIDTH) {
            TableField("Sorte", sorte, { sorte = it; userEdited = true }, Modifier.weight(1.5f), onFocus = onFocusGained)
            TableField(
                label = "Soll (L)",
                value = sollText,
                onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*$"))) { sollText = new; userEdited = true } },
                modifier = Modifier.width(68.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
                keyboardType = KeyboardType.Number,
                onFocus = onFocusGained
            )
            TableField(
                label = "Ist (L)",
                value = aktuellText,
                onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*$"))) { aktuellText = new; userEdited = true } },
                modifier = Modifier.width(68.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
                keyboardType = KeyboardType.Number,
                onFocus = onFocusGained
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(DELETE_WIDTH)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun AddWineStockDialog(
    factory: AppViewModelFactory,
    defaultYear: Int,
    onDismiss: () -> Unit,
    onAdd: (Int, String, Double, Double) -> Unit
) {
    var jahr by remember { mutableStateOf(defaultYear.toString()) }
    var sorte by remember { mutableStateOf("") }
    var soll by remember { mutableStateOf("0") }
    var aktuell by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ScaledContent(factory) { Text("Neue Position") } },
        text = {
            ScaledContent(factory) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jahr,
                        onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]{0,4}$"))) jahr = new },
                        label = { Text("Jahr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = sorte, onValueChange = { sorte = it }, label = { Text("Sorte") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = soll,
                        onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*$"))) soll = new },
                        label = { Text("Soll-Menge (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = aktuell,
                        onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*$"))) aktuell = new },
                        label = { Text("Ist-Menge (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            ScaledContent(factory) {
                TextButton(onClick = {
                    val jahrValue = jahr.toIntOrNull()
                    if (jahrValue == null || jahrValue < 2000) { error = "Bitte ein gültiges Jahr eingeben."; return@TextButton }
                    if (sorte.isBlank()) { error = "Bitte eine Sorte eingeben."; return@TextButton }
                    val sollValue = if (soll.isBlank()) 0.0 else soll.toIntOrNull()?.toDouble()
                    val aktuellValue = if (aktuell.isBlank()) 0.0 else aktuell.toIntOrNull()?.toDouble()
                    if (sollValue == null || aktuellValue == null) { error = "Bitte gültige Zahlen eingeben."; return@TextButton }
                    onAdd(jahrValue, sorte.trim(), sollValue, aktuellValue)
                }) { Text("Hinzufügen") }
            }
        },
        dismissButton = { ScaledContent(factory) { TextButton(onClick = onDismiss) { Text("Abbrechen") } } }
    )
}
