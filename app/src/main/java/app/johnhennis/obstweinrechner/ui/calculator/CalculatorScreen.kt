package app.johnhennis.obstweinrechner.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.johnhennis.obstweinrechner.data.CalculationResult
import app.johnhennis.obstweinrechner.data.FruitRecipe
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.common.CellarTopAppBar
import app.johnhennis.obstweinrechner.ui.common.ResultRow
import app.johnhennis.obstweinrechner.ui.common.ScaledContent
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val EPS = 0.0001

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    factory: AppViewModelFactory,
    onOpenRecipes: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val viewModel: CalculatorViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CellarTopAppBar(
                title = "Obstwein-Rechner",
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menü")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenRecipes) { Text("Rezepte") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(12.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FruitDropdown(
                factory = factory,
                recipes = uiState.recipes,
                selected = uiState.selectedRecipe,
                onSelected = viewModel::onRecipeSelected
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.mode == InputMode.LITER,
                    onClick = { viewModel.onModeChanged(InputMode.LITER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("Ziel-Liter") }
                SegmentedButton(
                    selected = uiState.mode == InputMode.FRUCHT_KG,
                    onClick = { viewModel.onModeChanged(InputMode.FRUCHT_KG) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("kg Frucht") }
            }

            when (uiState.mode) {
                InputMode.LITER -> OutlinedTextField(
                    value = uiState.literText,
                    onValueChange = viewModel::onLiterChanged,
                    label = { Text("Ziel-Menge Wein (Liter)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) viewModel.onLiterChanged("") }
                )
                InputMode.FRUCHT_KG -> OutlinedTextField(
                    value = uiState.fruchtKgText,
                    onValueChange = viewModel::onFruchtKgChanged,
                    label = { Text("Verfügbare Frucht (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) viewModel.onFruchtKgChanged("") }
                )
            }

            if (uiState.selectedRecipe != null && uiState.result != null) {
                ResultCard(recipeName = uiState.selectedRecipe!!.name, result = uiState.result!!)
            } else {
                Text(
                    "Bitte Frucht auswählen und eine gültige Menge eingeben.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedTextField(
                value = uiState.notiz,
                onValueChange = viewModel::onNotizChanged,
                label = { Text("Notiz zu dieser Sorte") },
                trailingIcon = {
                    if (uiState.notiz.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onNotizChanged("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Notiz löschen")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged {
                        if (it.isFocused) {
                            coroutineScope.launch {
                                // Tastatur-Animation braucht etwas, bis die Scroll-Obergrenze
                                // ihren finalen Wert erreicht - mehrfach nachscrollen statt
                                // einmalig zu früh (mit fester Wartezeit) zu raten.
                                repeat(8) {
                                    delay(60)
                                    scrollState.animateScrollTo(scrollState.maxValue)
                                }
                            }
                        }
                    }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FruitDropdown(
    factory: AppViewModelFactory,
    recipes: List<FruitRecipe>,
    selected: FruitRecipe?,
    onSelected: (FruitRecipe) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Frucht") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            ScaledContent(factory) {
                recipes.forEach { recipe ->
                    DropdownMenuItem(
                        text = { Text(recipe.name) },
                        onClick = {
                            onSelected(recipe)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultCard(recipeName: String, result: CalculationResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Rezept für $recipeName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary)
            HorizontalDivider(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
            ResultRow("Ziel-Menge Wein", "${fmt(result.zielLiter)} L", highlight = true)
            if (result.fruchtKg > EPS) ResultRow("Fruchtmenge", "${fmt(result.fruchtKg)} kg")
            if (result.saftLiter > EPS) ResultRow("Ausbeute Saft", "${fmt(result.saftLiter)} L")
            if (result.wasserLiter > EPS) ResultRow("Wasser", "${fmt(result.wasserLiter)} L")
            if (result.zuckerKg > EPS) ResultRow("Zucker", "${fmt(result.zuckerKg)} kg")
            if (result.milchsaeureGramm > EPS) ResultRow("Milchsäure", "${fmt(result.milchsaeureGramm)} g")
            if (result.antigelKleinMl > EPS) ResultRow("Antigel klein", "${fmt(result.antigelKleinMl)} ml")
            if (result.antigelGrossMl > EPS) ResultRow("Antigel groß", "${fmt(result.antigelGrossMl)} ml")
            if (result.hefeSorte.isNotBlank()) ResultRow("Hefe", result.hefeSorte)
            result.zusatzMengen.forEach { (name, menge) ->
                if (menge > EPS) ResultRow(name, fmt(menge))
            }
        }
    }
}

private fun fmt(value: Double): String = String.format(Locale.GERMANY, "%.2f", value)
