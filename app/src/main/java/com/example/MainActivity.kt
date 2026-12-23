package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Queue
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.PostmasterRepository
import com.example.ui.AuthScreen
import com.example.ui.PostmasterViewModel
import com.example.ui.UiState
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarSchedulerScreen
import com.example.ui.screens.ComposerScreen
import com.example.ui.screens.ConnectedAccountsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.IntegrationGuideScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PostHistoryScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SecurityAndAuditScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.signOutUser
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VioletPurple
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                PostmasterRootApp()
            }
        }
    }
}

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val primaryDestinations = listOf(
    NavDestination("dashboard", "Home", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
    NavDestination("groups", "Groups", Icons.Outlined.Groups, Icons.Rounded.Groups),
    NavDestination("compose", "Compose", Icons.Outlined.EditNote, Icons.Rounded.EditNote),
    NavDestination("queue", "Queue", Icons.Outlined.Queue, Icons.Rounded.Queue),
    NavDestination("more", "More", Icons.Outlined.MoreHoriz, Icons.Rounded.MoreHoriz),
)

private val secondaryTitles = mapOf(
    "connected_accounts" to "Connected Accounts",
    "calendar" to "Calendar & Scheduler",
    "history" to "Post History & Drafts",
    "analytics" to "Analytics",
    "notifications" to "Notifications",
    "guide" to "Integration Guide",
    "admin" to "Super Admin Console",
    "security" to "Security & Audit Logs",
    "settings" to "Settings",
)

@Composable
private fun PostmasterRootApp() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(user = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PostmasterViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PostmasterViewModel(
                    repository = PostmasterRepository(db),
                    currentUserId = user.uid,
                    currentUserName = user.displayName.orEmpty(),
                    currentUserEmail = user.email.orEmpty(),
                    currentUserPhotoUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val accountsState by viewModel.accountsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val telegramSession by viewModel.telegramSession.collectAsStateWithLifecycle()
    val selectedComposerGroupIds by viewModel.selectedGroupIdsForComposer.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val accounts = (accountsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val jobs = (jobsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
    val secondaryTitle = secondaryTitles[currentRoute]

    val navigatePrimary: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo("dashboard") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = DeepNavySurface,
                    contentColor = Color.White,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    primaryDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigatePrimary(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.icon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = ElectricBlue,
                                indicatorColor = VioletPurple.copy(alpha = 0.28f),
                                unselectedIconColor = Color(0xFF94A3B8),
                                unselectedTextColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.testTag("rail_${dest.route}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (secondaryTitle != null) {
                        CenterAlignedTopAppBar(
                            title = { Text(secondaryTitle, style = MaterialTheme.typography.titleMedium) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("topbar_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Navigate back"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = DeepNavySurface,
                                titleContentColor = Color.White,
                                navigationIconContentColor = ElectricBlue
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && secondaryTitle == null) {
                        NavigationBar(
                            containerColor = DeepNavySurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            primaryDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigatePrimary(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.icon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricBlue,
                                        selectedTextColor = ElectricBlue,
                                        indicatorColor = VioletPurple.copy(alpha = 0.28f),
                                        unselectedIconColor = Color(0xFF94A3B8),
                                        unselectedTextColor = Color(0xFF94A3B8)
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard"
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                profile = profile,
                                groups = groups,
                                posts = posts,
                                jobs = jobs,
                                notifications = notifications,
                                auditLogs = auditLogs,
                                hasTelegramSession = telegramSession.hasSessionToken,
                                onCreatePost = { navigatePrimary("compose") },
                                onAddGroup = { navigatePrimary("groups") },
                                onConnectPlatform = { navController.navigate("connected_accounts") },
                                onSchedulePost = { navController.navigate("calendar") },
                                onOpenNotifications = { navController.navigate("notifications") },
                                onOpenQueue = { navigatePrimary("queue") }
                            )
                        }
                        composable("groups") {
                            GroupsScreen(
                                groups = groups,
                                selectedIds = selectedComposerGroupIds,
                                hasTelegramSession = telegramSession.hasSessionToken,
                                onSelectionChange = viewModel::setComposerSelectedGroups,
                                onSaveGroup = viewModel::saveGroup,
                                onDeleteGroup = viewModel::deleteGroup,
                                onVerifyTelegramGroup = viewModel::verifyTelegramGroup,
                                onComposeWithSelected = { navigatePrimary("compose") }
                            )
                        }
                        composable("compose") {
                            ComposerScreen(
                                groups = groups,
                                preselectedIds = selectedComposerGroupIds,
                                defaultTimezone = profile?.timezone ?: "UTC",
                                hasTelegramSession = telegramSession.hasSessionToken,
                                isBusy = isBusy,
                                onSubmitPost = viewModel::createPost,
                                onNavigateToGroups = { navigatePrimary("groups") },
                                onNavigateToQueue = { navigatePrimary("queue") }
                            )
                        }
                        composable("queue") {
                            QueueScreen(
                                jobs = jobs,
                                queuePaused = profile?.queuePaused == true,
                                onTogglePause = { viewModel.toggleQueuePaused(profile?.queuePaused == true) },
                                onMarkManualPublished = viewModel::markJobPublishedManually,
                                onRetryJob = viewModel::retryJob,
                                onCancelJob = viewModel::cancelJob,
                                onRescheduleJob = { job, millis -> viewModel.rescheduleJob(job, millis, job.recurrenceEnum()) },
                                onMoveJob = { job, delta -> viewModel.moveJobPosition(job, delta, jobs) },
                                onCopiedFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                        composable("more") {
                            MoreHubScreen(
                                unreadNotifications = notifications.count { !it.read },
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }
                        composable("connected_accounts") {
                            ConnectedAccountsScreen(
                                accounts = accounts,
                                telegramSession = telegramSession,
                                onVerifyTelegramBot = viewModel::verifyTelegramBot,
                                onClearTelegramToken = viewModel::clearTelegramSessionToken
                            )
                        }
                        composable("calendar") {
                            CalendarSchedulerScreen(
                                jobs = jobs,
                                onOpenQueue = { navigatePrimary("queue") },
                                onCreatePost = { navigatePrimary("compose") }
                            )
                        }
                        composable("history") {
                            PostHistoryScreen(
                                posts = posts,
                                jobs = jobs,
                                onDeleteDraft = viewModel::deleteDraftPost
                            )
                        }
                        composable("analytics") {
                            AnalyticsScreen(
                                groups = groups,
                                posts = posts,
                                jobs = jobs
                            )
                        }
                        composable("notifications") {
                            NotificationsScreen(
                                notifications = notifications,
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) }
                            )
                        }
                        composable("guide") {
                            IntegrationGuideScreen()
                        }
                        composable("admin") {
                            SuperAdminScreen(
                                profile = profile,
                                groups = groups,
                                jobs = jobs,
                                auditLogs = auditLogs
                            )
                        }
                        composable("security") {
                            SecurityAndAuditScreen(
                                profile = profile,
                                auditLogs = auditLogs,
                                onToggleTwoFactor = viewModel::toggleTwoFactorPrep
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                profile = profile,
                                onUpdateTimezone = viewModel::updateTimezone,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
