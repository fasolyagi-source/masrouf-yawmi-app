package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.ExpenseEntity
import com.example.ui.components.EntrySheetMode
import com.example.ui.components.ExpenseEntryBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SummaryScreen
import com.example.voice.ArabicVoiceManager
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SUMMARY = "summary"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val appDestinations = listOf(
    NavDestination(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_SUMMARY, R.string.nav_summary, Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    NavDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun MasroofApp(
    viewModel: ExpenseViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val summaryState by viewModel.summaryUiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val totalStoredCount by viewModel.totalStoredCount.collectAsStateWithLifecycle()
    val pendingRoute by viewModel.pendingRoute.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    var showEntrySheet by remember { mutableStateOf(false) }
    var entryMode by remember { mutableStateOf(EntrySheetMode.VOICE) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var initialPhrase by remember { mutableStateOf("") }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val voiceManager = remember(context) {
        ArabicVoiceManager(context) { /* Final text handled reactively via StateFlow */ }
    }
    val voiceState by voiceManager.state.collectAsStateWithLifecycle()

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.destroy() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted && showEntrySheet && entryMode == EntrySheetMode.VOICE) {
            voiceManager.startListening()
        }
    }

    // Handle deep link route from notification tap
    LaunchedEffect(pendingRoute) {
        val target = pendingRoute
        if (target != null && target in listOf(ROUTE_HOME, ROUTE_SUMMARY, ROUTE_SETTINGS)) {
            if (target == ROUTE_SUMMARY) viewModel.resetSummaryToToday()
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            viewModel.setPendingRoute(null)
        }
    }

    fun openVoiceSheet(prefillPhrase: String = "") {
        editingExpense = null
        initialPhrase = prefillPhrase
        entryMode = EntrySheetMode.VOICE
        voiceManager.reset()
        showEntrySheet = true
        if (prefillPhrase.isEmpty()) {
            if (hasMicPermission) {
                voiceManager.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun openManualSheet(expense: ExpenseEntity? = null) {
        editingExpense = expense
        initialPhrase = ""
        entryMode = EntrySheetMode.MANUAL
        voiceManager.stopListening()
        showEntrySheet = true
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    appDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag("nav_${dest.route}")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            appDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = currentRoute == ROUTE_HOME,
                        enter = scaleIn(),
                        exit = scaleOut()
                    ) {
                        LargeFloatingActionButton(
                            onClick = { openVoiceSheet() },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 12.dp
                            ),
                            modifier = Modifier
                                .size(76.dp)
                                .testTag("voice_fab_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.voice_fab_desc),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                },
                floatingActionButtonPosition = FabPosition.Center
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = homeState,
                            onSelectCategory = viewModel::selectCategory,
                            onSelectScope = viewModel::selectScope,
                            onOpenManualAdd = { openManualSheet(null) },
                            onTryPhrase = { phrase -> openVoiceSheet(prefillPhrase = phrase) },
                            onEditExpense = { expense -> openManualSheet(expense) },
                            onDeleteExpense = { expense -> expenseToDelete = expense }
                        )
                    }

                    composable(ROUTE_SUMMARY) {
                        SummaryScreen(
                            uiState = summaryState,
                            onPreviousDay = { viewModel.shiftSummaryDay(-1) },
                            onNextDay = { viewModel.shiftSummaryDay(1) }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            totalStoredCount = totalStoredCount,
                            onPeriodicEnabledChange = viewModel::updatePeriodicEnabled,
                            onPeriodicIntervalChange = viewModel::updatePeriodicInterval,
                            onEveningEnabledChange = viewModel::updateEveningEnabled,
                            onEveningTimeChange = viewModel::updateEveningTime,
                            onCurrencyChange = viewModel::updateCurrency,
                            onSendTestNotification = viewModel::sendTestNotification,
                            onClearAllData = viewModel::clearAllExpenses,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEntrySheet) {
        ExpenseEntryBottomSheet(
            mode = entryMode,
            editingExpense = editingExpense,
            initialPhrase = initialPhrase,
            currencySymbol = settings.currencySymbol,
            hasMicPermission = hasMicPermission,
            voiceState = voiceState,
            onRequestMicPermission = {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onStartListening = {
                if (hasMicPermission) voiceManager.startListening()
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onStopListening = { voiceManager.stopListening() },
            onSwitchMode = { nextMode ->
                entryMode = nextMode
                if (nextMode == EntrySheetMode.VOICE && hasMicPermission) {
                    voiceManager.startListening()
                }
            },
            onSave = { amount, category, note, fromVoice ->
                val currentEditing = editingExpense
                if (currentEditing != null) {
                    viewModel.updateExpense(currentEditing, amount, category, note)
                } else {
                    viewModel.addExpense(amount, category, note, fromVoice)
                }
                showEntrySheet = false
                editingExpense = null
                initialPhrase = ""
                voiceManager.reset()
            },
            onDismiss = {
                showEntrySheet = false
                editingExpense = null
                initialPhrase = ""
                voiceManager.reset()
            }
        )
    }

    val pendingDelete = expenseToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text(stringResource(R.string.delete_expense_title)) },
            text = { Text(stringResource(R.string.delete_expense_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(pendingDelete)
                        expenseToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
