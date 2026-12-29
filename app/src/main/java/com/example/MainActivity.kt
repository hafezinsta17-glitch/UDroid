package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.navigation.Routes
import com.example.ui.screens.ArchitectureScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImagesScreen
import com.example.ui.screens.WizardScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.UDroidTheme

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val darkMode by vm.darkMode.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UDroidTheme(darkTheme = darkMode) {
                    UDroidApp(vm = vm, darkMode = darkMode)
                }
            }
        }
    }
}

@Composable
private fun UDroidApp(
    vm: MainViewModel,
    darkMode: Boolean
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val report by vm.deviceReport.collectAsStateWithLifecycle()
    val environments by vm.environments.collectAsStateWithLifecycle()
    val importedImages by vm.importedImages.collectAsStateWithLifecycle()
    val channelsState by vm.channelsState.collectAsStateWithLifecycle()
    val isImporting by vm.isImporting.collectAsStateWithLifecycle()
    val phantomAck by vm.phantomAcknowledged.collectAsStateWithLifecycle()
    val consoleEntries by vm.consoleEntries.collectAsStateWithLifecycle()
    val isRunningCmd by vm.isRunningCommand.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    val navItems = remember {
        listOf(
            NavItem(Routes.HOME, R.string.nav_home, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
            NavItem(Routes.IMAGES, R.string.nav_images, Icons.Filled.Layers, Icons.Outlined.Layers, "nav_images"),
            NavItem(Routes.CONSOLE, R.string.nav_console, Icons.Filled.Terminal, Icons.Outlined.Terminal, "nav_console"),
            NavItem(Routes.ARCH, R.string.nav_arch, Icons.Filled.Architecture, Icons.Outlined.Architecture, "nav_arch")
        )
    }

    val showChrome = currentRoute in navItems.map { it.route }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                report = report,
                                environments = environments,
                                darkMode = darkMode,
                                onToggleTheme = vm::toggleTheme,
                                onRescan = vm::rescanDevice,
                                onOpenWizard = { navController.navigate(Routes.WIZARD) },
                                onOpenConsole = { navigateTop(Routes.CONSOLE) },
                                onOpenEnvironment = { envId ->
                                    navController.navigate(Routes.detailRoute(envId))
                                },
                                onDeleteEnvironment = vm::deleteEnvironment
                            )
                        }

                        composable(Routes.IMAGES) {
                            ImagesScreen(
                                channelsState = channelsState,
                                importedImages = importedImages,
                                isImporting = isImporting,
                                onFetchChannels = vm::fetchUbportsChannels,
                                onImportLocal = { uri -> vm.importLocalRootfs(uri) },
                                onDeleteImage = vm::deleteImportedImage
                            )
                        }

                        composable(Routes.CONSOLE) {
                            ConsoleScreen(
                                entries = consoleEntries,
                                isRunning = isRunningCmd,
                                onRunCommand = vm::runConsoleCommand,
                                onClear = vm::clearConsole
                            )
                        }

                        composable(Routes.ARCH) {
                            ArchitectureScreen()
                        }

                        composable(Routes.WIZARD) {
                            WizardScreen(
                                report = report,
                                channelsState = channelsState,
                                importedImages = importedImages,
                                isImporting = isImporting,
                                phantomAck = phantomAck,
                                onSetPhantomAck = vm::setPhantomAcknowledged,
                                onFetchChannels = vm::fetchUbportsChannels,
                                onImportLocal = { uri, cb -> vm.importLocalRootfs(uri, cb) },
                                onFinish = { name, source, imgId, bridge, renderer, ram, res ->
                                    vm.createEnvironment(
                                        name = name,
                                        channelOrSource = source,
                                        rootfsImageId = imgId,
                                        bridgeMode = bridge,
                                        renderer = renderer,
                                        ramLimitMb = ram,
                                        resolution = res
                                    ) { newId ->
                                        navController.navigate(Routes.detailRoute(newId)) {
                                            popUpTo(Routes.HOME)
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.DETAIL,
                            arguments = listOf(navArgument("envId") { type = NavType.LongType })
                        ) { entry ->
                            val envId = entry.arguments?.getLong("envId") ?: 0L
                            val profile by vm.observeEnvironment(envId).collectAsStateWithLifecycle(initialValue = null)
                            val logs by vm.observeLogs(envId).collectAsStateWithLifecycle(initialValue = emptyList())
                            val prepScript = profile?.let { vm.buildPrepScript(it) }.orEmpty()

                            DetailScreen(
                                profile = profile,
                                logs = logs,
                                prepScript = prepScript,
                                onRunPreflight = vm::runPreflightCheck,
                                onOpenConsole = { navigateTop(Routes.CONSOLE) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
