package app.johnhennis.obstweinrechner.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CellarTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val scale = LocalDensity.current.fontScale
    val heading = Modifier.semantics { heading() }
    val titleStyle = if (scale > 1.2f) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
    val style = titleStyle.copy(lineBreak = LineBreak.Heading, hyphens = Hyphens.Auto)
    // Die M3-Leiste hat eine feste Höhe. Bei großer Schrift darf der Titel mitwachsen.
    if (scale > 1.2f) {
        Surface(modifier, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
            Row(
                Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navigationIcon()
                Text(title, heading.weight(1f).padding(6.dp), style = style)
                actions()
            }
        }
        return
    }
    TopAppBar(
        title = { Text(title, heading, style = style) },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.primaryContainer,
            scrolledContainerColor = colors.primaryContainer,
            titleContentColor = colors.onPrimaryContainer,
            navigationIconContentColor = colors.onPrimaryContainer,
            actionIconContentColor = colors.onPrimaryContainer
        )
    )
}

@Composable
internal fun CellarCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

@Composable
internal fun ResultRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
            modifier = Modifier.weight(if (LocalDensity.current.fontScale > 1.3f) 1.22f else 1f)
        )
        Text(
            value,
            style = if (highlight) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun Modifier.tableHeader() = fillMaxWidth()
    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
    .padding(vertical = 6.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrashActions(
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    restoreLabel: String = "Wiederherstellen"
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onRestore) { Text(restoreLabel) }
        TextButton(onClick = onDelete) {
            Text("Endgültig löschen", color = MaterialTheme.colorScheme.error)
        }
    }
}

// Unterhalb der Mindestbreite verschieben sich Kopf und Eingabezeilen gemeinsam.
@Composable
internal fun TableRow(
    scroll: ScrollState,
    minWidth: Dp,
    header: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxOf(maxWidth, minWidth * LocalDensity.current.fontScale.coerceAtLeast(1f))
        val row = Modifier.horizontalScroll(scroll).width(width)
        Row(
            modifier = if (header) row.tableHeader() else row.padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

// Kompakter Innenrand für Tabellenzellen, mit der gleichen M3-Kontur wie in den Formularen.
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TableField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    onFocus: () -> Unit = {},
    onFocusLost: () -> Unit = {}
) {
    val interaction = remember { MutableInteractionSource() }
    // Namen und Notizen vollständig anzeigen, beim Bearbeiten wie bisher einzeilig scrollen.
    val focused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 48.dp)
            .semantics { contentDescription = label }
            .onFocusChanged { if (it.isFocused) onFocus() else onFocusLost() },
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = colors.onSurface, lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto
        ),
        singleLine = focused,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        cursorBrush = SolidColor(colors.primary),
        interactionSource = interaction,
        decorationBox = { input ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = input,
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interaction,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    )
}

@Composable
internal fun QuantityFields(
    name: @Composable (Modifier) -> Unit,
    quantity: @Composable (Modifier) -> Unit,
    remove: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 270.dp * LocalDensity.current.fontScale
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                name(Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    quantity(Modifier.weight(1f))
                    remove()
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                name(Modifier.weight(1.6f))
                quantity(Modifier.weight(1f))
                remove()
            }
        }
    }
}
