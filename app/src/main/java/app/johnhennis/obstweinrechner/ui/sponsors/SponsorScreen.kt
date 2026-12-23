package app.johnhennis.obstweinrechner.ui.sponsors

import androidx.compose.foundation.background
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
import androidx.compose.material3.Checkbox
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
import app.johnhennis.obstweinrechner.data.FruitSponsor
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.InlineListEditor
import app.johnhennis.obstweinrechner.ui.common.InlineListField
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import app.johnhennis.obstweinrechner.ui.common.rememberInlineListEditor
import app.johnhennis.obstweinrechner.ui.common.tableHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SponsorScreen(
    factory: AppViewModelFactory,
    onOpenMenu: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val viewModel: SponsorViewModel = viewModel(factory = factory)
    val yearGroups by viewModel.yearGroups.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteYear by remember { mutableStateOf<Int?>(null) }
    var confirmDeleteSponsor by remember { mutableStateOf<FruitSponsor?>(null) }
    var expandedYear by rememberSaveable { mutableStateOf<Int?>(viewModel.currentYear) }

    val listState = rememberLazyListState()
    val editor = rememberInlineListEditor(listState)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Obstsponsoren",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Sponsor hinzufügen")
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
                Text("Noch keine Sponsoren erfasst. Oben rechts mit + einen neuen hinzufügen.", style = MaterialTheme.typography.bodyMedium)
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
                                        "${group.jahr} (${group.sponsors.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { confirmDeleteYear = group.jahr }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Jahr ${group.jahr} in den Papierkorb", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (isExpanded) {
                                Row(
                                    modifier = Modifier.tableHeader(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ColumnLabel("Wer", Modifier.weight(1f))
                                    ColumnLabel("Sorte", Modifier.weight(1f))
                                    Spacer(Modifier.width(48.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                    if (isExpanded) {
                        items(group.sponsors, key = { "row_${it.id}" }, contentType = { "row" }) { item ->
                            SponsorRow(
                                editor = editor,
                                sponsor = item,
                                pendingEdit = { viewModel.pendingEdit(item) },
                                onUpdate = { viewModel.editSponsor(it) },
                                onUpdateImmediately = viewModel::updateSponsor,
                                onDelete = { confirmDeleteSponsor = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddSponsorDialog(
            factory = factory,
            defaultYear = viewModel.currentYear,
            onDismiss = { showAdd = false },
            onAdd = { jahr, wer, sorte ->
                viewModel.addSponsor(jahr, wer, sorte)
                expandedYear = jahr
                showAdd = false
            }
        )
    }

    confirmDeleteYear?.let { jahr ->
        AlertDialog(
            onDismissRequest = { confirmDeleteYear = null },
            title = { ScaledContent(factory) { Text("Jahr $jahr in den Papierkorb?") } },
            text = { ScaledContent(factory) { Text("Alle Sponsoren aus $jahr wandern in den Papierkorb und können dort wiederhergestellt werden.") } },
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

    confirmDeleteSponsor?.let { sponsor ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSponsor = null },
            title = { ScaledContent(factory) { Text("In den Papierkorb verschieben?") } },
            text = { ScaledContent(factory) { Text("\"${sponsor.wer} – ${sponsor.sorte}\" wandert in den Papierkorb und kann dort wiederhergestellt werden.") } },
            confirmButton = {
                ScaledContent(factory) {
                    TextButton(onClick = { viewModel.deleteSponsor(sponsor); confirmDeleteSponsor = null }) {
                        Text("In den Papierkorb", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { ScaledContent(factory) { TextButton(onClick = { confirmDeleteSponsor = null }) { Text("Abbrechen") } } }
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
private fun SponsorRow(
    editor: InlineListEditor,
    sponsor: FruitSponsor,
    pendingEdit: () -> FruitSponsor,
    onUpdate: (FruitSponsor) -> Unit,
    onUpdateImmediately: (FruitSponsor) -> Unit,
    onDelete: () -> Unit
) {
    val initial = remember(sponsor) { pendingEdit() }
    val rowKey = "row_${sponsor.id}"
    var wer by remember(sponsor.id, initial.wer) { mutableStateOf(initial.wer) }
    var sorte by remember(sponsor.id, initial.sorte) { mutableStateOf(initial.sorte) }

    fun saveDraft() {
        onUpdate(sponsor.copy(wer = wer, sorte = sorte))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
            .padding(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            InlineListField(editor, rowKey, "Wer", wer, { wer = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
            InlineListField(editor, rowKey, "Sorte", sorte, { sorte = it; saveDraft() }, Modifier.weight(1f), showLabel = true)
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
            }
        }
        Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = sponsor.geschenkt,
                onCheckedChange = { onUpdateImmediately(sponsor.copy(wer = wer, sorte = sorte, geschenkt = it)) }
            )
            Text("Geschenkt", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AddSponsorDialog(
    factory: AppViewModelFactory,
    defaultYear: Int,
    onDismiss: () -> Unit,
    onAdd: (Int, String, String) -> Unit
) {
    var jahr by remember { mutableStateOf(defaultYear.toString()) }
    var wer by remember { mutableStateOf("") }
    var sorte by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ScaledContent(factory) { Text("Neuer Sponsor") } },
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
                    OutlinedTextField(value = wer, onValueChange = { wer = it }, label = { Text("Wer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sorte, onValueChange = { sorte = it }, label = { Text("Sorte") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            ScaledContent(factory) {
                TextButton(onClick = {
                    val jahrValue = jahr.toIntOrNull()
                    if (jahrValue == null || jahrValue < 2000) { error = "Bitte ein gültiges Jahr eingeben."; return@TextButton }
                    if (wer.isBlank()) { error = "Bitte angeben, wer gespendet hat."; return@TextButton }
                    onAdd(jahrValue, wer.trim(), sorte.trim())
                }) { Text("Hinzufügen") }
            }
        },
        dismissButton = { ScaledContent(factory) { TextButton(onClick = onDismiss) { Text("Abbrechen") } } }
    )
}
