package app.johnhennis.obstweinrechner.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

internal data class ListCell(val rowKey: String, val field: String)

@Stable
internal class InlineListEditor {
    var activeCell by mutableStateOf<ListCell?>(null)
        private set

    fun open(cell: ListCell) {
        activeCell = cell
    }

    fun close(cell: ListCell? = activeCell) {
        if (activeCell == cell) activeCell = null
    }
}

@Composable
internal fun rememberInlineListEditor(listState: LazyListState): InlineListEditor {
    val editor = remember(listState) { InlineListEditor() }
    editor.activeCell?.let { cell ->
        LaunchedEffect(cell, listState) {
            // Der Tastaturfokus kann eine bereits herausgescrollte Zeile in der Komposition halten.
            snapshotFlow {
                val layout = listState.layoutInfo
                layout.visibleItemsInfo.any {
                    it.key == cell.rowKey &&
                        it.offset + it.size > layout.viewportStartOffset &&
                        it.offset < layout.viewportEndOffset
                }
            }.first { !it }
            editor.close(cell)
        }
    }
    return editor
}

@Composable
internal fun InlineListField(
    editor: InlineListEditor,
    rowKey: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldKey: String = label,
    keyboardType: KeyboardType = KeyboardType.Text,
    showLabel: Boolean = false,
    onEditingFinished: () -> Unit = {}
) {
    val activeCell = editor.activeCell
    if (activeCell?.rowKey == rowKey && activeCell.field == fieldKey) {
        val requester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        var focused by remember { mutableStateOf(false) }
        val onFinished by rememberUpdatedState(onEditingFinished)
        if (showLabel) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = modifier.focusRequester(requester).onFocusChanged {
                    if (it.isFocused) focused = true
                    else if (focused) editor.close(activeCell)
                }
            )
        } else {
            TableField(
                label = label,
                value = value,
                onValueChange = onValueChange,
                modifier = modifier.focusRequester(requester),
                keyboardType = keyboardType,
                onFocus = { focused = true },
                onFocusLost = { if (focused) editor.close(activeCell) }
            )
        }
        LaunchedEffect(activeCell) {
            requester.requestFocus()
            keyboard?.show()
        }
        DisposableEffect(activeCell) {
            onDispose {
                editor.close(activeCell)
                onFinished()
            }
        }
        return
    }

    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier.heightIn(min = if (showLabel) 56.dp else 48.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(role = Role.Button, onClickLabel = "$label bearbeiten") {
                editor.open(ListCell(rowKey, fieldKey))
            }
            .semantics { contentDescription = label }
            .padding(horizontal = if (showLabel) 12.dp else 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            if (showLabel) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                value,
                style = if (showLabel) MaterialTheme.typography.bodySmall
                else MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto)
            )
        }
    }
}

internal data class ListTableLayout(val modifier: Modifier, val fontScale: Float)

internal fun listTableLayout(maxWidth: Dp, minWidth: Dp, scale: Float, scroll: ScrollState): ListTableLayout {
    val width = minWidth * scale
    val modifier = if (width > maxWidth) Modifier.horizontalScroll(scroll).width(width) else Modifier.fillMaxWidth()
    return ListTableLayout(modifier, scale)
}

@Composable
internal fun ListTableRow(
    table: ListTableLayout,
    header: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = if (header) table.modifier.tableHeader() else table.modifier.padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
