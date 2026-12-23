package app.johnhennis.obstweinrechner.ui.weinprobe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.WeinprobeEntry
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.InlineListEditor
import app.johnhennis.obstweinrechner.ui.common.InlineListField
import app.johnhennis.obstweinrechner.ui.common.ListTableLayout
import app.johnhennis.obstweinrechner.ui.common.ListTableRow
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.listTableLayout
import app.johnhennis.obstweinrechner.ui.common.rememberInlineListEditor
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val TABLE_WIDTH = 270.dp
private val DELETE_WIDTH = 48.dp

private fun displayDate(iso: String): String = try {
    java.time.LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
} catch (e: Exception) {
    iso
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeinprobeScreen(
    factory: AppViewModelFactory,
    onOpenMenu: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val viewModel: WeinprobeViewModel = viewModel(factory = factory)
    val dateGroups by viewModel.dateGroups.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteDatum by remember { mutableStateOf<String?>(null) }
    var confirmDeleteEntry by remember { mutableStateOf<WeinprobeEntry?>(null) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var expandedDatum by rememberSaveable { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val editor = rememberInlineListEditor(listState)

    val tableScroll = rememberScrollState()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Weinprobe",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Weinprobe anlegen")
                    }
                    IconButton(onClick = onOpenTrash) {
                        Icon(Icons.Filled.Delete, contentDescription = "Papierkorb öffnen")
                    }
                }
            )
        }
    ) { padding ->
        if (dateGroups.isEmpty()) {
            Column(modifier = Modifier.padding(padding).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("Noch keine Weinprobe angelegt. Oben rechts mit + eine neue anlegen - übernimmt automatisch alle Sorten mit Ist-Bestand aus dem Weinbestand.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            BoxWithConstraints(Modifier.padding(padding).padding(horizontal = 12.dp).fillMaxWidth().imePadding()) {
                val table = listTableLayout(maxWidth, TABLE_WIDTH, LocalDensity.current.fontScale.coerceAtLeast(1f), tableScroll)
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    dateGroups.forEach { group ->
                        val isExpanded = group.datum == expandedDatum
                        item(key = "header_${group.datum}", contentType = "header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editor.close(); expandedDatum = if (isExpanded) null else group.datum }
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
                                            "${displayDate(group.datum)} (${group.entries.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { confirmDeleteDatum = group.datum }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Diese Weinprobe in den Papierkorb", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isExpanded) {
                                    ListTableRow(table, header = true) {
                                        ColumnLabel("Sorte", Modifier.weight(1f))
                                        ColumnLabel("Bemerkung", Modifier.weight(1.8f))
                                        Spacer(Modifier.width(DELETE_WIDTH))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                        if (isExpanded) {
                            items(group.entries, key = { "row_${it.id}" }, contentType = { "row" }) { item ->
                                WeinprobeRow(
                                    table = table,
                                    editor = editor,
                                    entry = item,
                                    pendingEdit = { viewModel.pendingEdit(item) },
                                    onUpdate = { viewModel.updateEntry(it) },
                                    onDelete = { confirmDeleteEntry = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddWeinprobeDialog(
            factory = factory,
            onDismiss = { showAdd = false },
            onConfirm = { datum ->
                showAdd = false
                viewModel.createWeinprobe(datum) { _, message ->
                    resultMessage = message
                    expandedDatum = datum
                }
            }
        )
    }

    confirmDeleteDatum?.let { datum ->
        AlertDialog(
            onDismissRequest = { confirmDeleteDatum = null },
            title = { ScaledContent(factory) { Text("Weinprobe in den Papierkorb?") } },
            text = { ScaledContent(factory) { Text("Alle Einträge vom ${displayDate(datum)} wandern in den Papierkorb und können dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteDatum(datum); confirmDeleteDatum = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteDatum = null }) { Text("Abbrechen") } } }
        )
    }

    confirmDeleteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmDeleteEntry = null },
            title = { ScaledContent(factory) { Text("In den Papierkorb verschieben?") } },
            text = { ScaledContent(factory) { Text("\"${entry.sorte}\" wandert in den Papierkorb und kann dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteEntry(entry); confirmDeleteEntry = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteEntry = null }) { Text("Abbrechen") } } }
        )
    }

    resultMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { resultMessage = null },
            title = { ScaledContent(factory) { Text("Weinprobe") } },
            text = { ScaledContent(factory) { Text(msg) } },
            confirmButton = { ScaledContent(factory) { TextButton(onClick = { resultMessage = null }) { Text("OK") } } }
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
private fun WeinprobeRow(
    table: ListTableLayout,
    editor: InlineListEditor,
    entry: WeinprobeEntry,
    pendingEdit: () -> WeinprobeEntry,
    onUpdate: (WeinprobeEntry) -> Unit,
    onDelete: () -> Unit
) {
    val initial = remember(entry) { pendingEdit() }
    val rowKey = "row_${entry.id}"
    var sorte by remember(entry.id, initial.sorte) { mutableStateOf(initial.sorte) }
    var bemerkung by remember(entry.id, initial.bemerkung) { mutableStateOf(initial.bemerkung) }

    fun saveDraft() {
        onUpdate(entry.copy(sorte = sorte, bemerkung = bemerkung))
    }

    Column {
        ListTableRow(table) {
            InlineListField(editor, rowKey, "Sorte", sorte, { sorte = it; saveDraft() }, Modifier.weight(1f))
            InlineListField(editor, rowKey, "Bemerkung", bemerkung, { bemerkung = it; saveDraft() }, Modifier.weight(1.8f))
            IconButton(onClick = onDelete, modifier = Modifier.size(DELETE_WIDTH)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWeinprobeDialog(
    factory: AppViewModelFactory,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            ScaledContent(factory) {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis ?: return@TextButton
                    val iso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        .format(DateTimeFormatter.ISO_LOCAL_DATE)
                    onConfirm(iso)
                }) { Text("Anlegen") }
            }
        },
        dismissButton = { ScaledContent(factory) { TextButton(onClick = onDismiss) { Text("Abbrechen") } } }
    ) {
        ScaledContent(factory) {
            DatePicker(state = datePickerState)
        }
    }
}
