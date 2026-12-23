package app.johnhennis.obstweinrechner.ui.prices

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.FruitPrice
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.InlineListEditor
import app.johnhennis.obstweinrechner.ui.common.InlineListField
import app.johnhennis.obstweinrechner.ui.common.ListTableLayout
import app.johnhennis.obstweinrechner.ui.common.ListTableRow
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.listTableLayout
import app.johnhennis.obstweinrechner.ui.common.rememberInlineListEditor
import java.util.Locale

private val TABLE_WIDTH = 336.dp
private val DELETE_WIDTH = 48.dp

private enum class SortColumn { FRUCHT, DATUM, PREIS, QUELLE }
private enum class SortDirection { ASC, DESC }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PricesScreen(
    factory: AppViewModelFactory,
    onOpenMenu: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val viewModel: PricesViewModel = viewModel(factory = factory)
    val yearGroups by viewModel.yearGroups.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteYear by remember { mutableStateOf<Int?>(null) }
    var confirmDeleteEntry by remember { mutableStateOf<FruitPrice?>(null) }
    var expandedYear by remember { mutableStateOf<Int?>(viewModel.currentYear) }
    var sortColumn by remember { mutableStateOf<SortColumn?>(null) }
    var sortDirection by remember { mutableStateOf(SortDirection.ASC) }

    fun onSortClick(column: SortColumn) {
        if (sortColumn == column) {
            sortDirection = if (sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
        } else {
            sortColumn = column
            sortDirection = SortDirection.ASC
        }
    }

    val expandedGroup = remember(yearGroups, expandedYear) {
        yearGroups.firstOrNull { it.jahr == expandedYear }
    }
    val sortedRows = remember(expandedGroup, sortColumn, sortDirection) {
        val rows = expandedGroup?.rows.orEmpty()
        val sorted = when (sortColumn) {
            SortColumn.FRUCHT -> rows.sortedBy { it.price.fruchtart.lowercase() }
            SortColumn.DATUM -> rows.sortedBy { it.price.datum.lowercase() }
            SortColumn.PREIS -> rows.sortedBy { it.price.preis }
            SortColumn.QUELLE -> rows.sortedBy { it.price.quelle.lowercase() }
            null -> rows
        }
        if (sortDirection == SortDirection.DESC) sorted.asReversed() else sorted
    }

    val tableScroll = rememberScrollState()
    val listState = rememberLazyListState()
    val editor = rememberInlineListEditor(listState)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Preise Obst",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Preis hinzufügen")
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
                Text("Noch keine Preise erfasst. Oben rechts mit + einen Preis hinzufügen.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            BoxWithConstraints(Modifier.padding(padding).padding(horizontal = 12.dp).fillMaxWidth().imePadding()) {
                val table = listTableLayout(maxWidth, TABLE_WIDTH, LocalDensity.current.fontScale.coerceAtLeast(1f), tableScroll)
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    yearGroups.forEach { group ->
                        val isExpanded = group.jahr == expandedYear
                        item(key = "header_${group.jahr}", contentType = "header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editor.close(); expandedYear = if (isExpanded) null else group.jahr }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                    Text(
                                        "${group.jahr} (${group.rows.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { confirmDeleteYear = group.jahr }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Jahr ${group.jahr} in den Papierkorb", modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider()
                        }
                        if (isExpanded) {
                            item(key = "columns_${group.jahr}", contentType = "columns") {
                                ListTableRow(table, header = true) {
                                    SortableColumnLabel(
                                        "Frucht", sortColumn == SortColumn.FRUCHT, sortDirection,
                                        { onSortClick(SortColumn.FRUCHT) }, Modifier.weight(1.3f)
                                    )
                                    SortableColumnLabel(
                                        "Datum", sortColumn == SortColumn.DATUM, sortDirection,
                                        { onSortClick(SortColumn.DATUM) }, Modifier.width(88.dp * table.fontScale)
                                    )
                                    SortableColumnLabel(
                                        "Preis €", sortColumn == SortColumn.PREIS, sortDirection,
                                        { onSortClick(SortColumn.PREIS) }, Modifier.width(62.dp * table.fontScale)
                                    )
                                    SortableColumnLabel(
                                        "Quelle", sortColumn == SortColumn.QUELLE, sortDirection,
                                        { onSortClick(SortColumn.QUELLE) }, Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(DELETE_WIDTH))
                                }
                            }
                            items(sortedRows, key = { "row_${it.price.id}" }, contentType = { "row" }) { row ->
                                PriceRow(
                                    table = table,
                                    editor = editor,
                                    row = row,
                                    pendingEdit = { viewModel.pendingEdit(row.price) },
                                    onUpdate = { viewModel.updateEntry(it) },
                                    onDelete = { confirmDeleteEntry = row.price }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddPriceDialog(
            factory = factory,
            defaultYear = viewModel.currentYear,
            onDismiss = { showAdd = false },
            onAdd = { j, f, d, p, q ->
                viewModel.addEntry(j, f, d, p, q)
                expandedYear = j
                showAdd = false
            }
        )
    }

    confirmDeleteYear?.let { jahr ->
        AlertDialog(
            onDismissRequest = { confirmDeleteYear = null },
            title = { ScaledContent(factory) { Text("Jahr $jahr in den Papierkorb?") } },
            text = { ScaledContent(factory) { Text("Alle Preise aus $jahr wandern in den Papierkorb und können dort wiederhergestellt werden.") } },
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

    confirmDeleteEntry?.let { price ->
        val bezeichnung = if (price.fruchtart.isBlank()) "diesen Eintrag" else "\"${price.fruchtart} ${price.jahr}\""
        AlertDialog(
            onDismissRequest = { confirmDeleteEntry = null },
            title = { ScaledContent(factory) { Text("In den Papierkorb verschieben?") } },
            text = { ScaledContent(factory) { Text("$bezeichnung wandert in den Papierkorb und kann dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteEntry(price); confirmDeleteEntry = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteEntry = null }) { Text("Abbrechen") } } }
        )
    }
}

@Composable
private fun SortableColumnLabel(
    text: String,
    active: Boolean,
    direction: SortDirection,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Row(
        modifier = modifier.clickable(onClick = onClick).heightIn(min = 48.dp).padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (active) {
            Icon(
                if (direction == SortDirection.ASC) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                contentDescription = if (direction == SortDirection.ASC) "Aufsteigend" else "Absteigend",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun PriceRow(
    table: ListTableLayout,
    editor: InlineListEditor,
    row: PriceRow,
    pendingEdit: () -> FruitPrice,
    onUpdate: (FruitPrice) -> Unit,
    onDelete: () -> Unit
) {
    val price = row.price
    val initial = remember(price) { pendingEdit() }
    val rowKey = "row_${price.id}"
    var fruchtart by remember(price.id, initial.fruchtart) { mutableStateOf(initial.fruchtart) }
    var datum by remember(price.id, initial.datum) { mutableStateOf(initial.datum) }
    var preisText by remember(price.id, initial.preis) { mutableStateOf(if (initial.preis == 0.0) "" else fmt(initial.preis)) }
    var quelle by remember(price.id, initial.quelle) { mutableStateOf(initial.quelle) }

    fun saveDraft() {
        onUpdate(
            price.copy(
                fruchtart = fruchtart,
                datum = datum,
                preis = preisText.replace(',', '.').toDoubleOrNull() ?: price.preis,
                quelle = quelle
            )
        )
    }

    Column {
        ListTableRow(table) {
            InlineListField(editor, rowKey, "Frucht", fruchtart, { fruchtart = it; saveDraft() }, Modifier.weight(1.3f))
            InlineListField(editor, rowKey, "Datum", datum, { datum = it; saveDraft() }, Modifier.width(88.dp * table.fontScale))
            InlineListField(
                editor, rowKey,
                label = "Preis €",
                value = preisText,
                onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*[.,]?[0-9]*$"))) { preisText = new; saveDraft() } },
                modifier = Modifier.width(62.dp * table.fontScale),
                keyboardType = KeyboardType.Decimal,
                onEditingFinished = {
                    preisText.replace(',', '.').toDoubleOrNull()?.let { preisText = fmt(it) }
                }
            )
            InlineListField(editor, rowKey, "Quelle", quelle, { quelle = it; saveDraft() }, Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(DELETE_WIDTH)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        if (row.vorjahresPreis != null) {
            Text(
                "Vorjahr: ${fmt(row.vorjahresPreis)} €",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun AddPriceDialog(
    factory: AppViewModelFactory,
    defaultYear: Int,
    onDismiss: () -> Unit,
    onAdd: (Int, String, String, Double, String) -> Unit
) {
    var jahr by remember { mutableStateOf(defaultYear.toString()) }
    var fruchtart by remember { mutableStateOf("") }
    var datum by remember { mutableStateOf("") }
    var preis by remember { mutableStateOf("") }
    var quelle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ScaledContent(factory) { Text("Neuer Preis") } },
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
                    OutlinedTextField(value = fruchtart, onValueChange = { fruchtart = it }, label = { Text("Fruchtart") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = datum, onValueChange = { datum = it }, label = { Text("Datum (z. B. 12.9.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = preis,
                        onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]*[.,]?[0-9]*$"))) preis = new },
                        label = { Text("Preis") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { focus ->
                            if (!focus.isFocused) {
                                preis.replace(',', '.').toDoubleOrNull()?.let { preis = fmt(it) }
                            }
                        }
                    )
                    OutlinedTextField(value = quelle, onValueChange = { quelle = it }, label = { Text("Quelle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            ScaledContent(factory) {
                TextButton(onClick = {
                    val jahrValue = jahr.toIntOrNull()
                    if (jahrValue == null || jahrValue < 2000) { error = "Bitte ein gültiges Jahr eingeben."; return@TextButton }
                    if (fruchtart.isBlank()) { error = "Bitte eine Fruchtart eingeben."; return@TextButton }
                    val preisValue = preis.replace(',', '.').toDoubleOrNull()
                    if (preisValue == null) { error = "Bitte einen gültigen Preis eingeben."; return@TextButton }
                    onAdd(jahrValue, fruchtart.trim(), datum.trim(), preisValue, quelle.trim())
                }) { Text("Hinzufügen") }
            }
        },
        dismissButton = { ScaledContent(factory) { TextButton(onClick = onDismiss) { Text("Abbrechen") } } }
    )
}

private fun fmt(value: Double): String = String.format(Locale.GERMANY, "%.2f", value)
