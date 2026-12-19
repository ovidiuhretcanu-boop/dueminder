package app.householdperiodic.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.householdperiodic.sync.GoogleAuth
import app.householdperiodic.ui.screens.AssetDetailScreen
import app.householdperiodic.ui.screens.AssetEditScreen
import app.householdperiodic.ui.screens.AssetsScreen
import app.householdperiodic.ui.screens.HomeScreen
import app.householdperiodic.ui.screens.ItemDetailScreen
import app.householdperiodic.ui.screens.ItemEditScreen
import app.householdperiodic.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Upcoming", Icons.Default.Event),
    Tab("assets", "Assets", Icons.Default.Home),
    Tab("settings", "Settings", Icons.Default.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(
    openItemId: String?,
    onItemOpened: () -> Unit,
    notificationsAllowed: Boolean,
    askNotifications: () -> Unit,
    vm: AppViewModel = viewModel(),
) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val authLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        vm.handleAuthResult(res.data)
    }
    val connect: () -> Unit = {
        scope.launch {
            try {
                when (val r = vm.startConnect()) {
                    is GoogleAuth.Result.Token -> vm.finishConnect(r.accessToken)
                    is GoogleAuth.Result.NeedsUser -> authLauncher.launch(IntentSenderRequest.Builder(r.intent.intentSender).build())
                }
            } catch (e: Exception) {
                vm.connectFailed(e.message ?: "Could not reach Google")
            }
        }
    }

    // Tapping a notification opens the item.
    LaunchedEffect(openItemId) {
        if (openItemId != null) { nav.navigate("item/$openItemId"); onItemOpened() }
    }

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tab = tabs.firstOrNull { it.route == route }

    Scaffold(
        topBar = { if (tab != null) TopAppBar(title = { Text(if (tab.route == "home") "Dueminder" else tab.label) }) },
        bottomBar = {
            if (tab != null) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = t.route == route,
                        onClick = { nav.switchTab(t.route) },
                        icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            when (route) {
                "home" -> FloatingActionButton(onClick = { nav.navigate("itemEdit") }) { Icon(Icons.Default.Add, "Add item") }
                "assets" -> FloatingActionButton(onClick = { nav.navigate("assetEdit") }) { Icon(Icons.Default.Add, "Add asset") }
                else -> {}
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home") {
            composable("home") { HomeScreen(vm, padding) { nav.navigate("item/$it") } }
            composable("assets") { AssetsScreen(vm, padding) { nav.navigate("asset/$it") } }
            composable("settings") { SettingsScreen(vm, padding, connect, notificationsAllowed, askNotifications) }
            composable("asset/{id}") { e ->
                val id = e.arguments?.getString("id")!!
                AssetDetailScreen(
                    vm, id, back = { nav.popBackStack() },
                    edit = { nav.navigate("assetEdit?id=$id") },
                    addItem = { nav.navigate("itemEdit?assetId=$id") },
                    openItem = { nav.navigate("item/$it") },
                )
            }
            composable("assetEdit?id={id}", listOf(navArgument("id") { type = NavType.StringType; nullable = true })) { e ->
                AssetEditScreen(vm, e.arguments?.getString("id")) { nav.popBackStack() }
            }
            composable("item/{id}") { e ->
                val id = e.arguments?.getString("id")!!
                ItemDetailScreen(vm, id, back = { nav.popBackStack() }, edit = { nav.navigate("itemEdit?id=$id") })
            }
            composable(
                "itemEdit?id={id}&assetId={assetId}",
                listOf(
                    navArgument("id") { type = NavType.StringType; nullable = true },
                    navArgument("assetId") { type = NavType.StringType; nullable = true },
                ),
            ) { e ->
                ItemEditScreen(vm, e.arguments?.getString("id"), e.arguments?.getString("assetId")) { nav.popBackStack() }
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo("home") { saveState = true }
    launchSingleTop = true
    restoreState = true
}
