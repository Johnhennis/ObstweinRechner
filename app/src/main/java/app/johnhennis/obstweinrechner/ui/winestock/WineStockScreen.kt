package app.johnhennis.obstweinrechner.ui.winestock

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.WineStockItem
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.TableField
import app.johnhennis.obstweinrechner.ui.common.tableHeader
import kotlinx.coroutines.flow.first

private val TABLE_WIDTH = 296.dp
private val DELETE_WIDTH = 48.dp
private val digits = Regex("^[0-9]*$")

private fun fmtWhole(v: Double): String = v.toLong().toString()

private enum class WineStockColumn(val label: String, val keyboardType: KeyboardType) {
    SORT("Sorte", KeyboardType.Text),
    PLANNED("Soll (L)", KeyboardType.Number),
    ACTUAL("Ist (L)", KeyboardType.Number)
}

private data class WineStockCell(val itemId: String, val column: WineStockColumn)

private data class WineStockTableLayout(val rowModifier: Modifier, val quantityWidth: Dp)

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

    var editingCell by remember { mutableStateOf<WineStockCell?>(null) }

    val tableScroll = rememberScrollState()
    val listState = rememberLazyListState()
    editingCell?.let { cell ->
        LaunchedEffect(cell) {
            // Ein fokussiertes Compose-Textfeld kann auch außerhalb des Sichtbereichs aktiv bleiben.
            snapshotFlow {
                val layout = listState.layoutInfo
                layout.visibleItemsInfo.any { item ->
                    item.key == "wine_${cell.itemId}" &&
                        item.offset + item.size > layout.viewportStartOffset &&
                        item.offset < layout.viewportEndOffset
                }
            }.first { visible -> !visible }
            if (editingCell == cell) editingCell = null
        }
    }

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
            BoxWithConstraints(Modifier.padding(padding).padding(horizontal = 12.dp).fillMaxWidth().imePadding()) {
                val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                val width = maxOf(maxWidth, TABLE_WIDTH * scale)
                val quantityWidth = 68.dp * scale
                val rowModifier = if (width > maxWidth) {
                    Modifier.horizontalScroll(tableScroll).width(width)
                } else {
                    Modifier.fillMaxWidth()
                }
                val table = WineStockTableLayout(rowModifier, quantityWidth)
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    yearGroups.forEach { group ->
                        val isExpanded = group.jahr == expandedYear
                        item(key = "header_${group.jahr}", contentType = "year") {
                            WineStockYearHeader(
                                group = group,
                                expanded = isExpanded,
                                table = table,
                                onToggle = {
                                    editingCell = null
                                    expandedYear = if (isExpanded) null else group.jahr
                                },
                                onDelete = { confirmDeleteYear = group.jahr }
                            )
                        }
                        if (isExpanded) {
                            items(group.items, key = { "wine_${it.id}" }, contentType = { "wine" }) { item ->
                                WineStockRow(
                                    table = table,
                                    item = item,
                                    pendingEdit = { viewModel.pendingEdit(item) },
                                    editingColumn = editingCell?.takeIf { it.itemId == item.id }?.column,
                                    onEdit = { editingCell = WineStockCell(item.id, it) },
                                    onFinishEditing = { column ->
                                        if (editingCell == WineStockCell(item.id, column)) editingCell = null
                                    },
                                    onUpdate = viewModel::updateItem,
                                    onDelete = { confirmDeleteItem = item }
                                )
                            }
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
private fun WineStockYearHeader(
    group: WineStockYearGroup,
    expanded: Boolean,
    table: WineStockTableLayout,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null
                    )
                    Text(
                        "${group.jahr} (${group.items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(DELETE_WIDTH)) {
                    Icon(
                        Icons.Filled.Delete,
                        tint = MaterialTheme.colorScheme.error,
                        contentDescription = "Jahr ${group.jahr} in den Papierkorb",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                "Soll: ${fmtWhole(group.sollSumme)} L    Ist: ${fmtWhole(group.aktuelleSumme)} L",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        if (expanded) {
            Row(
                modifier = table.rowModifier.tableHeader(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColumnLabel(
                    "Sorte (${group.items.size}) – ${group.vorhandenAnzahl} vorhanden",
                    Modifier.weight(1.5f)
                )
                ColumnLabel("Soll (L)", Modifier.width(table.quantityWidth))
                ColumnLabel("Ist (L)", Modifier.width(table.quantityWidth))
                Spacer(Modifier.width(DELETE_WIDTH))
            }
        }
        HorizontalDivider()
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
    table: WineStockTableLayout,
    item: WineStockItem,
    pendingEdit: () -> WineStockItem,
    editingColumn: WineStockColumn?,
    onEdit: (WineStockColumn) -> Unit,
    onFinishEditing: (WineStockColumn) -> Unit,
    onUpdate: (WineStockItem) -> Unit,
    onDelete: () -> Unit
) {
    val initial = remember(item.id) { pendingEdit() }
    var sorte by remember(item.id) { mutableStateOf(initial.sorte) }
    var sollText by remember(item.id) { mutableStateOf(fmtWhole(initial.sollmenge)) }
    var aktuellText by remember(item.id) { mutableStateOf(fmtWhole(initial.aktuelleMenge)) }

    fun saveDraft() {
        onUpdate(
            item.copy(
                sorte = sorte,
                sollmenge = sollText.toIntOrNull()?.toDouble() ?: item.sollmenge,
                aktuelleMenge = aktuellText.toIntOrNull()?.toDouble() ?: item.aktuelleMenge
            )
        )
    }

    Column {
        Row(
            modifier = table.rowModifier.padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WineStockField(
                WineStockColumn.SORT, sorte, editingColumn, Modifier.weight(1.5f),
                onEdit, onFinishEditing
            ) {
                sorte = it
                saveDraft()
            }
            WineStockField(
                WineStockColumn.PLANNED, sollText, editingColumn, Modifier.width(table.quantityWidth),
                onEdit, onFinishEditing
            ) { value ->
                if (value.matches(digits)) {
                    sollText = value
                    saveDraft()
                }
            }
            WineStockField(
                WineStockColumn.ACTUAL, aktuellText, editingColumn, Modifier.width(table.quantityWidth),
                onEdit, onFinishEditing
            ) { value ->
                if (value.matches(digits)) {
                    aktuellText = value
                    saveDraft()
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(DELETE_WIDTH)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun WineStockField(
    column: WineStockColumn,
    value: String,
    editingColumn: WineStockColumn?,
    modifier: Modifier,
    onEdit: (WineStockColumn) -> Unit,
    onFinishEditing: (WineStockColumn) -> Unit,
    onValueChange: (String) -> Unit
) {
    if (editingColumn == column) {
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        var focused by remember { mutableStateOf(false) }
        TableField(
            label = column.label,
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.focusRequester(focusRequester),
            keyboardType = column.keyboardType,
            onFocus = { focused = true },
            onFocusLost = { if (focused) onFinishEditing(column) }
        )
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
        DisposableEffect(Unit) {
            onDispose { onFinishEditing(column) }
        }
    } else {
        val shape = MaterialTheme.shapes.extraSmall
        Box(
            modifier = modifier.heightIn(min = 48.dp)
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                .clickable(role = Role.Button, onClickLabel = "${column.label} bearbeiten") { onEdit(column) }
                .semantics { contentDescription = column.label }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto
                )
            )
        }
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
                        onValueChange = { new -> if (new.matches(digits)) soll = new },
                        label = { Text("Soll-Menge (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = aktuell,
                        onValueChange = { new -> if (new.matches(digits)) aktuell = new },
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
