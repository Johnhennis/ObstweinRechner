package app.johnhennis.obstweinrechner.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.StockItem
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.InlineListEditor
import app.johnhennis.obstweinrechner.ui.common.InlineListField
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.rememberInlineListEditor

private fun tryParse(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

private fun fmtNum(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    factory: AppViewModelFactory,
    onOpenMenu: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val viewModel: StockViewModel = viewModel(factory = factory)
    val yearGroups by viewModel.yearGroups.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteYear by remember { mutableStateOf<Int?>(null) }
    var confirmDeleteItem by remember { mutableStateOf<StockItem?>(null) }
    var confirmNewYear by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var expandedYear by rememberSaveable { mutableStateOf<Int?>(null) }

    val latestYear = yearGroups.maxOfOrNull { it.jahr }

    val listState = rememberLazyListState()
    val editor = rememberInlineListEditor(listState)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Bestandsliste",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Position hinzufügen")
                    }
                    if (latestYear != null) {
                        IconButton(onClick = { confirmNewYear = true }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Neues Jahr anlegen")
                        }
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
                yearGroups.forEach { group ->
                    val isExpanded = group.jahr == expandedYear
                    item(key = "header_${group.jahr}", contentType = "header") {
                        Column {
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
                                        "${group.jahr} (${group.items.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { confirmDeleteYear = group.jahr }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Jahr ${group.jahr} in den Papierkorb", modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                    if (isExpanded) {
                        items(group.items, key = { "row_${it.id}" }, contentType = { "row" }) { item ->
                            StockRow(
                                editor = editor,
                                item = item,
                                pendingEdit = { viewModel.pendingEdit(item) },
                                onUpdate = { viewModel.updateItem(it) },
                                onDelete = { confirmDeleteItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddStockDialog(
            factory = factory,
            defaultYear = viewModel.currentYear,
            onDismiss = { showAdd = false },
            onAdd = { jahr, art, quelle, bv, bedarf, rest ->
                viewModel.addItem(jahr, art, quelle, bv, bedarf, rest)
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
            text = { ScaledContent(factory) { Text("\"${item.art}\" wandert in den Papierkorb und kann dort wiederhergestellt werden.") } },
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

    if (confirmNewYear && latestYear != null) {
        AlertDialog(
            onDismissRequest = { confirmNewYear = false },
            title = { ScaledContent(factory) { Text("Jahr ${latestYear + 1} anlegen?") } },
            text = {
                ScaledContent(factory) {
                    Text("Alle Positionen aus $latestYear werden übernommen: Bestand = bisheriger Rest, Bedarf = bisheriger Bedarf (als Ausgangswert, du kannst ihn anpassen). Rest bleibt offen, bis du ihn einträgst.")
                }
            },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = {
                        confirmNewYear = false
                        viewModel.createNextYear { _, message ->
                            resultMessage = message
                            expandedYear = latestYear + 1
                        }
                    }) { Text("Anlegen") }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmNewYear = false }) { Text("Abbrechen") } } }
        )
    }

    resultMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { resultMessage = null },
            title = { ScaledContent(factory) { Text("Bestandsliste") } },
            text = { ScaledContent(factory) { Text(msg) } },
            confirmButton = { ScaledContent(factory) { TextButton(onClick = { resultMessage = null }) { Text("OK") } } }
        )
    }
}

@Composable
private fun StockRow(
    editor: InlineListEditor,
    item: StockItem,
    pendingEdit: () -> StockItem,
    onUpdate: (StockItem) -> Unit,
    onDelete: () -> Unit
) {
    val initial = remember(item) { pendingEdit() }
    val rowKey = "row_${item.id}"
    var art by remember(item.id, initial.art) { mutableStateOf(initial.art) }
    var quelle by remember(item.id, initial.quelle) { mutableStateOf(initial.quelle) }
    var bestandVorjahr by remember(item.id, initial.bestandVorjahr) { mutableStateOf(initial.bestandVorjahr) }
    var bedarf by remember(item.id, initial.bedarf) { mutableStateOf(initial.bedarf) }
    var rest by remember(item.id, initial.rest) { mutableStateOf(initial.rest) }

    fun saveDraft() {
        onUpdate(item.copy(art = art, quelle = quelle, bestandVorjahr = bestandVorjahr, bedarf = bedarf, rest = rest))
    }

    val bedarfNum = tryParse(bedarf)
    val verbraucht = bedarfNum?.let { bd -> tryParse(rest)?.let { r -> bd - r } }

    // Eigener, leicht abgesetzter Hintergrund pro Position statt nur einem
    // dünnen Strich dazwischen - klar erkennbare Abgrenzung, aber bewusst
    // ohne Schatten/Elevation wie ein echtes Card, um bei vielen Positionen
    // performant zu bleiben.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
            .padding(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            InlineListField(editor, rowKey, "Art", art, { art = it; saveDraft() }, Modifier.weight(1.4f), showLabel = true)
            InlineListField(editor, rowKey, "Quelle", quelle, { quelle = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        Row(
            modifier = Modifier.padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InlineListField(editor, rowKey, "Bestand", bestandVorjahr, { bestandVorjahr = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
            InlineListField(editor, rowKey, "Bedarf", bedarf, { bedarf = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
            InlineListField(editor, rowKey, "Rest", rest, { rest = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
        }
        if (verbraucht != null) {
            Text(
                "Verbraucht: ${fmtNum(verbraucht)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun AddStockDialog(
    factory: AppViewModelFactory,
    defaultYear: Int,
    onDismiss: () -> Unit,
    onAdd: (Int, String, String, String, String, String) -> Unit
) {
    var jahr by remember { mutableStateOf(defaultYear.toString()) }
    var art by remember { mutableStateOf("") }
    var quelle by remember { mutableStateOf("") }
    var bestandVorjahr by remember { mutableStateOf("") }
    var bedarf by remember { mutableStateOf("") }
    var rest by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ScaledContent(factory) { Text("Neue Position") } },
        text = {
            ScaledContent(factory) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = jahr,
                        onValueChange = { new -> if (new.isEmpty() || new.matches(Regex("^[0-9]{0,4}$"))) jahr = new },
                        label = { Text("Jahr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = art, onValueChange = { art = it }, label = { Text("Art") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = quelle, onValueChange = { quelle = it }, label = { Text("Quelle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bestandVorjahr, onValueChange = { bestandVorjahr = it }, label = { Text("Bestand") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bedarf, onValueChange = { bedarf = it }, label = { Text("Bedarf") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = rest, onValueChange = { rest = it }, label = { Text("Rest") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            ScaledContent(factory) {
                TextButton(onClick = {
                    val jahrValue = jahr.toIntOrNull()
                    if (jahrValue == null || jahrValue < 2000) { error = "Bitte ein gültiges Jahr eingeben."; return@TextButton }
                    if (art.isBlank()) { error = "Bitte eine Art eingeben."; return@TextButton }
                    onAdd(jahrValue, art.trim(), quelle.trim(), bestandVorjahr.trim(), bedarf.trim(), rest.trim())
                }) { Text("Hinzufügen") }
            }
        },
        dismissButton = { ScaledContent(factory) { TextButton(onClick = onDismiss) { Text("Abbrechen") } } }
    )
}
