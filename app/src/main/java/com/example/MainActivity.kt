package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.NuetronAiRepository
import com.example.auth.authStateFlow
import com.example.data.NuetronRepository
import com.example.data.ThemeAccent
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.floating.NuetronFloatingService
import com.example.i18n.NuetronLanguages
import com.example.market.MarketRepository
import com.example.ui.components.DraggableInAppFloatingCore
import com.example.ui.components.NuetronBackground
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.NuetronTheme
import com.example.ui.theme.SilverMuted
import com.example.viewmodel.NuetronViewModel
import com.example.voice.NuetronVoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_ASSISTANT = "assistant"
const val ROUTE_HUB = "hub"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    private var openAssistantOnLaunch by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        openAssistantOnLaunch = intent?.getBooleanExtra(NuetronFloatingService.EXTRA_OPEN_ASSISTANT, false) == true

        enableEdgeToEdge()
        setContent {
            NuetronRoot(
                openAssistantTrigger = openAssistantOnLaunch,
                onAssistantTriggerConsumed = { openAssistantOnLaunch = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(NuetronFloatingService.EXTRA_OPEN_ASSISTANT, false)) {
            openAssistantOnLaunch = true
        }
    }
}

@Composable
private fun NuetronRoot(
    openAssistantTrigger: Boolean,
    onAssistantTriggerConsumed: () -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        NuetronTheme {
            AuthScreen(onAuthSuccess = { /* AuthStateFlow updates automatically */ })
        }
    } else {
        val uid = user.uid
        key(uid) {
            NuetronAuthenticatedApp(
                currentUserId = uid,
                displayName = user.displayName ?: "NUETRON User",
                email = user.email,
                openAssistantTrigger = openAssistantTrigger,
                onAssistantTriggerConsumed = onAssistantTriggerConsumed
            )
        }
    }
}

@Composable
private fun NuetronAuthenticatedApp(
    currentUserId: String,
    displayName: String,
    email: String?,
    openAssistantTrigger: Boolean,
    onAssistantTriggerConsumed: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: NuetronViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NuetronViewModel(
                    repository = NuetronRepository(db),
                    aiRepository = NuetronAiRepository(),
                    marketRepository = MarketRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val voiceEngine = remember { NuetronVoiceEngine(context.applicationContext) }
    DisposableEffect(Unit) {
        voiceEngine.initTts()
        onDispose { voiceEngine.release() }
    }

    LaunchedEffect(currentUserId) {
        viewModel.ensureProfile(displayName, email)
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val langCode = profile?.languageCode ?: "en-IN"
    val uttaraKannada = profile?.uttaraKannadaDialect ?: false
    val accent = ThemeAccent.fromRaw(profile?.themeAccent)
    val labels = NuetronLanguages.labelsFor(langCode, uttaraKannada)

    val coreState by viewModel.coreState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val consentsState by viewModel.consentsState.collectAsStateWithLifecycle()
    val marketState by viewModel.marketState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val voiceTranscript by viewModel.voiceTranscript.collectAsStateWithLifecycle()
    val pendingCallNumber by viewModel.pendingCallNumber.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mobileTelemetry by viewModel.mobileTelemetry.collectAsStateWithLifecycle()
    val floatingRunning by NuetronFloatingService.isRunning.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(openAssistantTrigger) {
        if (openAssistantTrigger) {
            navController.navigate(ROUTE_ASSISTANT) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onAssistantTriggerConsumed()
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides NuetronLanguages.layoutDirectionFor(langCode)
    ) {
        NuetronTheme(accent = accent) {
            NuetronBackground {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    val navItems = listOf(
                        Triple(ROUTE_DASHBOARD, labels.navHome, Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
                        Triple(ROUTE_ASSISTANT, labels.navAssistant, Icons.Filled.AutoAwesome to Icons.Outlined.AutoAwesome),
                        Triple(ROUTE_HUB, labels.navHub, Icons.Filled.Hub to Icons.Outlined.Hub),
                        Triple(ROUTE_SETTINGS, labels.navSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
                    )

                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        contentWindowInsets = WindowInsets.navigationBars,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = DeepNavy.copy(alpha = 0.96f),
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navItems.forEach { (route, label, icons) ->
                                        val selected = currentRoute == route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) icons.first else icons.second,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = IcyCyan,
                                                selectedTextColor = IcyCyan,
                                                indicatorColor = ElectricBlue.copy(alpha = 0.22f),
                                                unselectedIconColor = SilverMuted,
                                                unselectedTextColor = SilverMuted
                                            ),
                                            modifier = Modifier.testTag("nav_$route")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = DeepNavy.copy(alpha = 0.92f)
                                ) {
                                    navItems.forEach { (route, label, icons) ->
                                        val selected = currentRoute == route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTab(route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) icons.first else icons.second,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("rail_$route")
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_DASHBOARD
                                ) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            profile = profile,
                                            coreState = coreState,
                                            remindersState = remindersState,
                                            voiceEngine = voiceEngine,
                                            viewModel = viewModel,
                                            onOpenAssistant = { navigateTab(ROUTE_ASSISTANT) },
                                            onOpenHub = { navigateTab(ROUTE_HUB) },
                                            onOpenSettings = { navigateTab(ROUTE_SETTINGS) }
                                        )
                                    }
                                    composable(ROUTE_ASSISTANT) {
                                        AssistantScreen(
                                            profile = profile,
                                            coreState = coreState,
                                            chatState = chatState,
                                            streamingReply = streamingReply,
                                            aiError = aiError,
                                            voiceTranscript = voiceTranscript,
                                            voiceEngine = voiceEngine,
                                            viewModel = viewModel
                                        )
                                    }
                                    composable(ROUTE_HUB) {
                                        HubScreen(
                                            profile = profile,
                                            walletState = walletState,
                                            consentsState = consentsState,
                                            marketState = marketState,
                                            watchlistState = watchlistState,
                                            mobileTelemetry = mobileTelemetry,
                                            viewModel = viewModel
                                        )
                                    }
                                    composable(ROUTE_SETTINGS) {
                                        SettingsScreen(
                                            profile = profile,
                                            floatingRunning = floatingRunning,
                                            viewModel = viewModel
                                        )
                                    }
                                }

                                // In-app draggable Floating Neural Core (always accessible inside NUETRON)
                                if (currentRoute != ROUTE_ASSISTANT) {
                                    DraggableInAppFloatingCore(
                                        coreState = coreState,
                                        onTap = { navigateTab(ROUTE_ASSISTANT) },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 18.dp, bottom = 18.dp)
                                    )
                                }
                            }
                        }
                    }

                    pendingCallNumber?.let { number ->
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissPendingCall() },
                            containerColor = MidnightBlack,
                            title = { Text("Confirm Phone Call", color = MetallicSilver) },
                            text = {
                                Text(
                                    "Open the Android phone dialer for $number?",
                                    color = SilverMuted
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.confirmAndOpenDialer(context) }) {
                                    Text("Open Dialer", color = IcyCyan)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissPendingCall() }) {
                                    Text("Cancel", color = SilverMuted)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
