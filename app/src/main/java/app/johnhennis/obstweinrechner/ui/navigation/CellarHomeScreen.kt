package app.johnhennis.obstweinrechner.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar

/** Direkteinstiege in bestehende Funktionen, ohne eigene Datenspeicherung. */
@Composable
internal fun CellarHomeScreen(
    destinations: List<CellarDestination>,
    onOpenMenu: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    val width = LocalConfiguration.current.screenWidthDp
    val minColumnWidth = when {
        fontScale > 1.3f -> 230.dp
        width >= 560 -> 176.dp
        width in 320..327 && fontScale <= 1f -> 144.dp
        else -> 148.dp
    }
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
        topBar = {
            CellarTopAppBar(
                title = "Obstwein-Rechner",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minColumnWidth),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(destinations, key = { it.route }) { destination ->
                val isPrimary = destination == destinations.firstOrNull()
                OutlinedCard(
                    onClick = { onNavigate(destination.route) },
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (isPrimary) colors.primaryContainer else colors.surface,
                        contentColor = if (isPrimary) colors.onPrimaryContainer else colors.onSurface
                    ),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(destination.icon, contentDescription = null,
                            tint = if (isPrimary) colors.onPrimaryContainer else colors.primary, modifier = Modifier.size(24.dp))
                        // Optionale Trennstellen nur für die Anzeige. TalkBack liest
                        // dieselben ungetrennten Bezeichnungen wie im Seitenmenü.
                        val label = when (destination.label) {
                            "Weinvorbestellung" -> "Weinvor\u00adbestellung"
                            "Obstsponsoren" -> "Obst\u00adsponsoren"
                            else -> destination.label
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading
                            ),
                            modifier = Modifier.weight(1f).clearAndSetSemantics {
                                text = AnnotatedString(destination.label)
                            }
                        )
                    }
                }
            }
        }
    }
}
