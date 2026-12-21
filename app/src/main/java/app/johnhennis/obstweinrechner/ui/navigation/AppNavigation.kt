package app.johnhennis.obstweinrechner.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.johnhennis.obstweinrechner.notifications.SCREEN_WINE_ORDER
import app.johnhennis.obstweinrechner.ui.AppViewModelFactory
import app.johnhennis.obstweinrechner.ui.calculator.CalculatorScreen
import app.johnhennis.obstweinrechner.ui.common.InAppUpdateChecker
import app.johnhennis.obstweinrechner.ui.common.NoInternetBanner
import app.johnhennis.obstweinrechner.ui.prices.PricesScreen
import app.johnhennis.obstweinrechner.ui.prices.PricesTrashScreen
import app.johnhennis.obstweinrechner.ui.recipes.RecipeListScreen
import app.johnhennis.obstweinrechner.ui.recipes.RecipeTrashScreen
import app.johnhennis.obstweinrechner.ui.schmalz.SchmalzScreen
import app.johnhennis.obstweinrechner.ui.settings.SettingsScreen
import app.johnhennis.obstweinrechner.ui.shopping.ShoppingListScreen
import app.johnhennis.obstweinrechner.ui.sponsors.SponsorScreen
import app.johnhennis.obstweinrechner.ui.sponsors.SponsorTrashScreen
import app.johnhennis.obstweinrechner.ui.stock.StockScreen
import app.johnhennis.obstweinrechner.ui.stock.StockTrashScreen
import app.johnhennis.obstweinrechner.ui.weinprobe.WeinprobeScreen
import app.johnhennis.obstweinrechner.ui.weinprobe.WeinprobeTrashScreen
import app.johnhennis.obstweinrechner.ui.wineorder.WineOrderScreen
import app.johnhennis.obstweinrechner.ui.wineorder.WineOrderTrashScreen
import app.johnhennis.obstweinrechner.ui.winestock.WineStockScreen
import app.johnhennis.obstweinrechner.ui.winestock.WineStockTrashScreen
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val WEIN = "wein"
    const val WEIN_RECIPES = "wein_recipes"
    const val WEIN_TRASH = "wein_trash"
    const val SCHMALZ = "schmalz"
    const val SHOPPING = "shopping"
    const val PRICES = "prices"
    const val PRICES_TRASH = "prices_trash"
    const val STOCK = "stock"
    const val STOCK_TRASH = "stock_trash"
    const val WINE_STOCK = "wine_stock"
    const val WINE_STOCK_TRASH = "wine_stock_trash"
    const val WEINPROBE = "weinprobe"
    const val WEINPROBE_TRASH = "weinprobe_trash"
    const val WINE_ORDER = "wine_order"
    const val WINE_ORDER_TRASH = "wine_order_trash"
    const val SPONSORS = "sponsors"
    const val SPONSORS_TRASH = "sponsors_trash"
    const val SETTINGS = "settings"
}

internal data class CellarDestination(val route: String, val label: String, val icon: ImageVector)

private val home = CellarDestination(Routes.HOME, "Übersicht", Icons.Filled.Home)
private val sections = listOf(
    "Herstellung" to listOf(
        CellarDestination(Routes.WEIN, "Wein-Rechner", Icons.Filled.WineBar),
        CellarDestination(Routes.WEIN_RECIPES, "Rezepte", Icons.AutoMirrored.Filled.MenuBook),
        CellarDestination(Routes.SCHMALZ, "Schmalz-Rechner", Icons.Filled.Kitchen)
    ),
    "Verwaltung" to listOf(
        CellarDestination(Routes.WINE_STOCK, "Weinbestand", Icons.Filled.Inventory2),
        CellarDestination(Routes.WEINPROBE, "Weinprobe", Icons.Filled.RateReview),
        CellarDestination(Routes.WINE_ORDER, "Weinvorbestellung", Icons.AutoMirrored.Filled.EventNote),
        CellarDestination(Routes.SPONSORS, "Obstsponsoren", Icons.Filled.VolunteerActivism),
        CellarDestination(Routes.STOCK, "Bestandsliste", Icons.Filled.Inventory),
        CellarDestination(Routes.SHOPPING, "Einkaufsliste", Icons.Filled.ShoppingCart),
        CellarDestination(Routes.PRICES, "Preise Obst", Icons.Filled.AttachMoney),
        CellarDestination(Routes.SETTINGS, "Einstellungen", Icons.Filled.Settings)
    )
)

@Composable
fun AppNavigation(
    factory: AppViewModelFactory,
    pendingOpenScreen: MutableState<String?>? = null
) {
    InAppUpdateChecker()

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .statusBarsPadding()
    ) {
        NoInternetBanner()

        val navController = rememberNavController()
        val navEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navEntry?.destination?.route
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        // Reagiert, wenn eine Benachrichtigung angetippt wurde (siehe
        // MainActivity) - springt einmalig zum gewuenschten Tab und
        // loescht die Zielangabe danach wieder, damit sie nicht bei jeder
        // Neuzusammensetzung erneut ausgeloest wird.
        if (pendingOpenScreen != null) {
            LaunchedEffect(pendingOpenScreen.value) {
                if (pendingOpenScreen.value == SCREEN_WINE_ORDER) {
                    navController.navigate(Routes.WINE_ORDER) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                    pendingOpenScreen.value = null
                }
            }
        }

        fun navigateToTopLevel(route: String) {
            scope.launch { drawerState.close() }
            // Home bleibt im Backstack. restoreState würde hier den zuletzt
            // gespeicherten Zielbildschirm statt der Übersicht öffnen.
            if (route == Routes.HOME) {
                navController.popBackStack(Routes.HOME, inclusive = false, saveState = true)
                return
            }
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        ModalNavigationDrawer(
            modifier = Modifier.weight(1f),
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Spacer(Modifier.height(12.dp))
                        Text("Obstwein-Rechner", style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                        NavigationDrawerItem(
                            label = { Text(home.label) },
                            icon = { Icon(home.icon, contentDescription = null) },
                            selected = currentRoute == home.route,
                            onClick = { navigateToTopLevel(home.route) },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        sections.forEach { (label, destinations) ->
                            Text(label, style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 24.dp, top = 14.dp, bottom = 4.dp))
                            destinations.forEach { destination ->
                                NavigationDrawerItem(
                                    label = { Text(destination.label) },
                                    icon = { Icon(destination.icon, contentDescription = null) },
                                    selected = currentRoute == destination.route,
                                    onClick = { navigateToTopLevel(destination.route) },
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    CellarHomeScreen(
                        destinations = sections.flatMap { it.second },
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onNavigate = { navigateToTopLevel(it) }
                    )
                }
                composable(Routes.WEIN) {
                    CalculatorScreen(
                        factory = factory,
                        onOpenRecipes = { navController.navigate(Routes.WEIN_RECIPES) },
                        onOpenMenu = { scope.launch { drawerState.open() } }
                    )
                }
                composable(Routes.WEIN_RECIPES) {
                    RecipeListScreen(
                        factory = factory,
                        onBack = { navController.popBackStack() },
                        onOpenTrash = { navController.navigate(Routes.WEIN_TRASH) }
                    )
                }
                composable(Routes.WEIN_TRASH) {
                    RecipeTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.SCHMALZ) {
                    SchmalzScreen(factory = factory, onOpenMenu = { scope.launch { drawerState.open() } })
                }
                composable(Routes.SHOPPING) {
                    ShoppingListScreen(factory = factory, onOpenMenu = { scope.launch { drawerState.open() } })
                }
                composable(Routes.PRICES) {
                    PricesScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.PRICES_TRASH) }
                    )
                }
                composable(Routes.PRICES_TRASH) {
                    PricesTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.STOCK) {
                    StockScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.STOCK_TRASH) }
                    )
                }
                composable(Routes.STOCK_TRASH) {
                    StockTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.WINE_STOCK) {
                    WineStockScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.WINE_STOCK_TRASH) }
                    )
                }
                composable(Routes.WINE_STOCK_TRASH) {
                    WineStockTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.WEINPROBE) {
                    WeinprobeScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.WEINPROBE_TRASH) }
                    )
                }
                composable(Routes.WEINPROBE_TRASH) {
                    WeinprobeTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.WINE_ORDER) {
                    WineOrderScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.WINE_ORDER_TRASH) }
                    )
                }
                composable(Routes.WINE_ORDER_TRASH) {
                    WineOrderTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.SPONSORS) {
                    SponsorScreen(
                        factory = factory,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenTrash = { navController.navigate(Routes.SPONSORS_TRASH) }
                    )
                }
                composable(Routes.SPONSORS_TRASH) {
                    SponsorTrashScreen(factory = factory, onBack = { navController.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(factory = factory, onOpenMenu = { scope.launch { drawerState.open() } })
                }
            }
        }

        // Nach dem NavHost registrieren, damit Zurück zuerst das Menü schließt.
        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }
}
