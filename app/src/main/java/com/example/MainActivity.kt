package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DigSafeAiRepository
import com.example.data.DigSafeRepository
import com.example.data.DigSafeSeedData
import com.example.data.RoadSegment
import com.example.data.UserRole
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.CurvedBottomNavBar
import com.example.ui.components.CurvedNavItem
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.OfflineDemoNoticeBar
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData
import com.example.viewmodel.WorkspaceState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class MobileNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private fun mobileTabs(s: AppStrings): List<MobileNavTab> = listOf(
    MobileNavTab("map", s.navMap, Icons.Filled.Map, Icons.Outlined.Map),
    MobileNavTab("plans", s.navPlans, Icons.Filled.Assignment, Icons.Outlined.Assignment),
    MobileNavTab("alerts", s.navUpdates, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsNone),
    MobileNavTab("tools", s.navMore, Icons.Filled.GridView, Icons.Outlined.GridView)
)

private fun homeRouteForRole(role: UserRole): String = when (role) {
    UserRole.CITIZEN -> "map"
    UserRole.UTILITY_COMPANY -> "utility_home"
    UserRole.AUDITOR -> "auditor_home"
    UserRole.TRAFFIC_AUTHORITY -> "traffic_home"
    else -> "bmc_home"
}

private fun tabsForRole(role: UserRole, s: AppStrings): List<MobileNavTab> = when (role) {
    UserRole.CITIZEN -> listOf(
        MobileNavTab("map", s.navMap, Icons.Filled.Map, Icons.Outlined.Map),
        MobileNavTab("plans", s.navPlans, Icons.Filled.Assignment, Icons.Outlined.Assignment),
        MobileNavTab("alerts", s.navUpdates, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsNone),
        MobileNavTab("tools", "Quality", Icons.Filled.Verified, Icons.Outlined.Verified)
    )
    UserRole.UTILITY_COMPANY -> listOf(
        MobileNavTab("utility_home", "Works", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        MobileNavTab("plans", "Proposals", Icons.Filled.AddTask, Icons.Outlined.AddTask),
        MobileNavTab("map", "Pipe Map", Icons.Filled.Layers, Icons.Outlined.Layers),
        MobileNavTab("handover", "Handover", Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload)
    )
    UserRole.AUDITOR -> listOf(
        MobileNavTab("auditor_home", "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        MobileNavTab("audit_alerts", "Alerts", Icons.Filled.ReportProblem, Icons.Outlined.ReportProblem),
        MobileNavTab("audit_contracts", "Contracts", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        MobileNavTab("audit_logs", "Logs", Icons.Filled.HistoryEdu, Icons.Outlined.HistoryEdu)
    )
    UserRole.TRAFFIC_AUTHORITY -> listOf(
        MobileNavTab("traffic_home", "Command", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        MobileNavTab("simulator", "Simulator", Icons.Filled.Traffic, Icons.Outlined.Traffic),
        MobileNavTab("advisories", "Advisories", Icons.Filled.AltRoute, Icons.Outlined.AltRoute),
        MobileNavTab("map", "Closures", Icons.Filled.Map, Icons.Outlined.Map)
    )
    else -> listOf( // MUNICIPAL_AUTHORITY & SUPER_ADMIN
        MobileNavTab("bmc_home", "Command", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        MobileNavTab("plans", "Approvals", Icons.Filled.Approval, Icons.Outlined.Approval),
        MobileNavTab("map", "Map", Icons.Filled.Map, Icons.Outlined.Map),
        MobileNavTab("tools", "QC & Ops", Icons.Filled.FactCheck, Icons.Outlined.FactCheck)
    )
}

private fun roleBadgeColors(role: UserRole): Pair<String, Color> = when (role) {
    UserRole.CITIZEN -> "CITIZEN" to BentoGreen
    UserRole.UTILITY_COMPANY -> "UTILITY" to BentoSky
    UserRole.AUDITOR -> "AUDIT" to BentoVolt
    UserRole.TRAFFIC_AUTHORITY -> "TRAFFIC" to BentoPink
    else -> "BMC" to BentoVolt
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // MUST execute before any Firebase SDK call or ViewModel initialization
        configureAppCheck(this, intent)

        setContent {
            val prefs = remember { AppPreferences(applicationContext) }
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle()
            val language by prefs.language.collectAsStateWithLifecycle()
            val hasSelectedLanguage by prefs.hasSelectedLanguage.collectAsStateWithLifecycle()

            val isDarkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DigSafeTheme(darkTheme = isDarkTheme, language = language) {
                DigSafeRootApp(
                    prefs = prefs,
                    themeMode = themeMode,
                    language = language,
                    hasSelectedLanguage = hasSelectedLanguage
                )
            }
        }
    }
}

@Composable
private fun DigSafeRootApp(
    prefs: AppPreferences,
    themeMode: ThemeMode,
    language: AppLanguage,
    hasSelectedLanguage: Boolean
) {
    if (!hasSelectedLanguage) {
        LanguageOnboardingScreen(
            initialLanguage = language,
            onConfirmLanguage = { chosen -> prefs.setLanguage(chosen) }
        )
        return
    }

    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isGuestMode by remember { mutableStateOf(false) }
    var offlineDemoRole by remember { mutableStateOf<UserRole?>(null) }
    var preferredLoginRole by remember { mutableStateOf<UserRole?>(null) }
    var sessionEpoch by remember { mutableIntStateOf(0) }

    val currentUser = authUser
    when {
        currentUser != null -> {
            LaunchedEffect(currentUser.uid) {
                isGuestMode = false
                offlineDemoRole = null
            }
            val sessionKey = "${currentUser.uid}_$sessionEpoch"
            key(sessionKey) {
                val context = LocalContext.current
                val appContext = context.applicationContext
                val viewModel: DigSafeViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            val dbId = appContext.getString(R.string.firestore_database_id)
                            val firestore = FirebaseFirestore.getInstance(dbId)
                            val repo = DigSafeRepository(firestore, Firebase.auth)
                            val aiRepo = DigSafeAiRepository()
                            DigSafeViewModel(
                                repository = repo,
                                aiRepository = aiRepo,
                                currentUserId = currentUser.uid,
                                userDisplayName = currentUser.displayName ?: "DigSafe User",
                                initialRole = preferredLoginRole
                            )
                        }
                    }
                )
                DigSafeAuthenticatedShell(
                    viewModel = viewModel,
                    prefs = prefs,
                    themeMode = themeMode,
                    language = language,
                    requestedRole = preferredLoginRole,
                    onSignedOut = {
                        preferredLoginRole = null
                        sessionEpoch += 1
                    }
                )
            }
        }
        offlineDemoRole != null -> {
            val demoRole = offlineDemoRole!!
            val demoData = remember(demoRole) { DigSafeSeedData.buildGuestWorkspaceData(demoRole) }
            if (demoRole == UserRole.CITIZEN) {
                DigSafeGuestShell(
                    data = demoData,
                    prefs = prefs,
                    themeMode = themeMode,
                    language = language,
                    demoBannerBadgeId = demoRole.badgeId,
                    onRequestSignIn = { offlineDemoRole = null }
                )
            } else {
                DigSafeOfflineDemoShell(
                    role = demoRole,
                    data = demoData,
                    prefs = prefs,
                    themeMode = themeMode,
                    language = language,
                    onRequestSignIn = { offlineDemoRole = null }
                )
            }
        }
        isGuestMode -> {
            val guestData = remember { DigSafeSeedData.buildGuestWorkspaceData(UserRole.CITIZEN) }
            DigSafeGuestShell(
                data = guestData,
                prefs = prefs,
                themeMode = themeMode,
                language = language,
                onRequestSignIn = { isGuestMode = false }
            )
        }
        else -> {
            AuthScreen(
                currentLanguage = language,
                onBeforeGoogleSignIn = { chosenRole ->
                    preferredLoginRole = chosenRole
                    sessionEpoch += 1
                },
                onAuthSuccess = { chosenRole ->
                    if (chosenRole != null) {
                        preferredLoginRole = chosenRole
                    }
                    isGuestMode = false
                    offlineDemoRole = null
                },
                onContinueAsGuest = {
                    offlineDemoRole = null
                    isGuestMode = true
                },
                onContinueAsOfflineDemo = { chosenRole ->
                    isGuestMode = false
                    offlineDemoRole = chosenRole
                }
            )
        }
    }
}

/**
 * Clean read-only Guest Mode shell (zero Firestore calls) with identical 4-tab mobile navigation,
 * settings access, and interactive BMC plan update notifications.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigSafeGuestShell(
    data: DigSafeWorkspaceData,
    prefs: AppPreferences,
    themeMode: ThemeMode,
    language: AppLanguage,
    demoBannerBadgeId: String? = null,
    onRequestSignIn: () -> Unit
) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val tabs = remember(s) { mobileTabs(s) }

    var currentRoute by remember { mutableStateOf("map") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var focusedRoadRequest by remember { mutableStateOf<RoadSegment?>(null) }
    var guestReadIds by remember { mutableStateOf(setOf<String>()) }

    val guestEffectiveData = remember(data, guestReadIds) {
        val updatedNotifs = data.notifications.map { n ->
            if (n.id in guestReadIds) n.copy(read = true) else n
        }
        data.copy(notifications = updatedNotifs)
    }
    val guestUnreadCount = remember(guestEffectiveData.notifications) {
        guestEffectiveData.notifications.count { it.category != "ANOMALY" && !it.read }
    }

    BackHandler(enabled = currentRoute != "map") {
        currentRoute = "map"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) DarkSurface else DeepNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_digsafe_logo),
                            contentDescription = "DIGSAFE",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "DIGSAFE",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("topbar_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (guestUnreadCount > 0) {
                                    Badge(containerColor = CriticalRed, contentColor = Color.White) {
                                        Text(guestUnreadCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = s.notificationsTitle
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("topbar_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = s.settingsTitle
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = if (isDark) 2.dp else 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentRoute = tab.route },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("bottom_nav_${tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (demoBannerBadgeId != null) {
                OfflineDemoNoticeBar(
                    message = "Offline Demo ($demoBannerBadgeId) — Read-only sample data.",
                    actionLabel = "SIGN IN",
                    onAction = onRequestSignIn
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                when (currentRoute) {
                    "map" -> GisMapScreen(
                        data = guestEffectiveData,
                        isGuestMode = true,
                        focusedRoadRequest = focusedRoadRequest,
                        onFocusedRoadHandled = { focusedRoadRequest = null },
                        onNavigateToPlanning = { currentRoute = "plans" },
                        onNavigateToAlerts = { currentRoute = "alerts" },
                        onRequestSignIn = onRequestSignIn
                    )
                    "plans" -> PlanningScreen(
                        data = guestEffectiveData,
                        viewModel = null,
                        isGuestMode = true,
                        onRequestSignIn = onRequestSignIn
                    )
                    "alerts" -> PublicPortalScreen(
                        data = guestEffectiveData,
                        isGuestMode = true,
                        onRequestSignIn = onRequestSignIn,
                        onSubmitCitizenReport = { _, _, _, _, _, _ -> onRequestSignIn() },
                        onModerateCitizenReport = { _, _, _ -> onRequestSignIn() },
                        onPublishAdvisory = { onRequestSignIn() }
                    )
                    "tools" -> GuestMoreHub(
                        data = guestEffectiveData,
                        onOpenSettings = { showSettingsSheet = true },
                        onRequestSignIn = onRequestSignIn
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            themeMode = themeMode,
            currentLanguage = language,
            onSelectTheme = { prefs.setThemeMode(it) },
            onSelectLanguage = { prefs.setLanguage(it) },
            onDismiss = { showSettingsSheet = false },
            activeRoleLabel = if (demoBannerBadgeId != null) s.roleCitizen else null,
            activeRoleBadgeId = demoBannerBadgeId,
            onSignIn = onRequestSignIn
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            data = guestEffectiveData,
            isCitizenOrGuest = true,
            onMarkRead = { id -> guestReadIds = guestReadIds + id },
            onOpenRoadOnMap = { road ->
                showNotificationsSheet = false
                focusedRoadRequest = road
                currentRoute = "map"
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun GuestMoreHub(
    data: DigSafeWorkspaceData,
    onOpenSettings: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val s = LocalAppStrings.current
    var guestToolsTab by remember { mutableIntStateOf(0) } // 0 = Quality Score, 1 = Account

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                HubSegmentChip("Quality Score", Icons.Default.Verified, guestToolsTab == 0, Modifier.weight(1f)) {
                    guestToolsTab = 0
                }
                HubSegmentChip("Account", Icons.Default.PersonOutline, guestToolsTab == 1, Modifier.weight(1f)) {
                    guestToolsTab = 1
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (guestToolsTab == 0) {
                ExecutionRestorationScreen(
                    data = data,
                    readOnlyCitizen = true,
                    isGuestMode = true,
                    onRequestSignIn = onRequestSignIn
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Sign In to DigSafe",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            HubBullet(Icons.Default.People, MaterialTheme.colorScheme.secondary, s.roleCitizen, s.roleCitizenSub)
                            HubBullet(Icons.Default.ElectricalServices, MaterialTheme.colorScheme.primary, s.roleCompany, s.roleCompanySub)
                            HubBullet(Icons.Default.AccountBalance, WarningAmber, s.roleBmc, s.roleBmcSub)
                            HubBullet(Icons.Default.FactCheck, Color(0xFFFBBF24), s.roleAuditor, s.roleAuditorSub)
                            HubBullet(Icons.Default.Traffic, Color(0xFFFB923C), s.roleTraffic, s.roleTrafficSub)
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onRequestSignIn,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign In with Google", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${s.settingsTitle} (${s.themeDark} / ${s.languageSection})")
                    }
                }
            }
        }
    }
}

@Composable
private fun HubBullet(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigSafeAuthenticatedShell(
    viewModel: DigSafeViewModel,
    prefs: AppPreferences,
    themeMode: ThemeMode,
    language: AppLanguage,
    requestedRole: UserRole? = null,
    onSignedOut: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val tabs = remember(s) { mobileTabs(s) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val seedingInProgress by viewModel.seedingInProgress.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val tenderAiState by viewModel.tenderAiState.collectAsStateWithLifecycle()
    val visionAiState by viewModel.visionAiState.collectAsStateWithLifecycle()
    val restorationVisionState by viewModel.restorationVisionState.collectAsStateWithLifecycle()

    val readyData = (workspaceState as? WorkspaceState.Ready)?.data
    val reqRole = requestedRole
    val isSwitchingRole = seedingInProgress && reqRole != null && readyData?.activeRole != reqRole
    val activeRole = if (isSwitchingRole) reqRole else (readyData?.activeRole ?: reqRole ?: UserRole.CITIZEN)
    val isCitizen = activeRole == UserRole.CITIZEN
    val roleTabs = remember(activeRole, s) { tabsForRole(activeRole, s) }
    val roleHome = remember(activeRole) { homeRouteForRole(activeRole) }
    val (roleBadgeText, roleBadgeTint) = remember(activeRole) { roleBadgeColors(activeRole) }

    var currentRoute by remember { mutableStateOf(homeRouteForRole(activeRole)) }
    var toolsSubTab by remember { mutableIntStateOf(0) } // 0 = Field QC, 1 = Contracts, 2 = Traffic Sim, 3 = Logs
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var focusedRoadRequest by remember { mutableStateOf<RoadSegment?>(null) }

    // Switch straight to each role's own home dashboard when role resolves
    LaunchedEffect(activeRole) {
        currentRoute = homeRouteForRole(activeRole)
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = currentRoute != roleHome) {
        currentRoute = roleHome
    }

    val unreadCount = remember(readyData?.notifications, isCitizen) {
        val list = readyData?.notifications.orEmpty()
        if (isCitizen) list.count { it.category != "ANOMALY" && !it.read }
        else list.count { !it.read }
    }
    val rolePillText = when (activeRole) {
        UserRole.CITIZEN -> s.roleCitizen
        UserRole.UTILITY_COMPANY -> "Company"
        UserRole.MUNICIPAL_AUTHORITY, UserRole.SUPER_ADMIN -> "BMC"
        UserRole.AUDITOR -> s.roleAuditor
        UserRole.TRAFFIC_AUTHORITY -> s.roleTraffic
        else -> activeRole.shortLabel
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isDark) DarkBackground else DeepNavy,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_digsafe_logo),
                                    contentDescription = "DIGSAFE",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "DIGSAFE",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = roleBadgeTint,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("topbar_role_badge")
                                ) {
                                    Text(
                                        text = roleBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BentoInk,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("topbar_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = CriticalRed, contentColor = Color.White) {
                                                Text(unreadCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = s.notificationsTitle
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = s.settingsTitle
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        CurvedBottomNavBar(
                            items = roleTabs.map {
                                CurvedNavItem(
                                    route = it.route,
                                    label = it.label,
                                    selectedIcon = it.selectedIcon,
                                    unselectedIcon = it.unselectedIcon
                                )
                            },
                            selectedRoute = currentRoute,
                            onSelect = { currentRoute = it }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (val state = workspaceState) {
                        is WorkspaceState.Loading -> LoadingWorkspaceView(seedingInProgress)
                        is WorkspaceState.Error -> ErrorWorkspaceView(
                            message = state.message,
                            onRetry = { viewModel.retrySync() },
                            onSignOut = {
                                signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                            }
                        )
                        is WorkspaceState.Ready -> {
                            if (seedingInProgress && (state.data.roads.isEmpty() || !state.data.profileLoaded || (requestedRole != null && state.data.activeRole != requestedRole))) {
                                LoadingWorkspaceView(seedingInProgress = true)
                            } else {
                                when (currentRoute) {
                                    // --- DEDICATED ROLE HOME DASHBOARDS ---
                                    "bmc_home" -> BmcCommandDashboard(
                                        data = state.data,
                                        onOpenApprovals = { currentRoute = "plans" },
                                        onOpenMap = { currentRoute = "map" },
                                        onOpenQc = {
                                            toolsSubTab = 0
                                            currentRoute = "tools"
                                        },
                                        onOpenRoadOnMap = { road ->
                                            focusedRoadRequest = road
                                            currentRoute = "map"
                                        }
                                    )
                                    "utility_home" -> UtilityOpsDashboard(
                                        data = state.data,
                                        onOpenProposals = { currentRoute = "plans" },
                                        onOpenPipeMap = { currentRoute = "map" },
                                        onOpenHandover = { currentRoute = "handover" }
                                    )
                                    "auditor_home" -> AuditorDashboard(
                                        data = state.data,
                                        onOpenAlerts = { currentRoute = "audit_alerts" },
                                        onOpenContracts = { currentRoute = "audit_contracts" },
                                        onOpenLogs = { currentRoute = "audit_logs" }
                                    )
                                    "traffic_home" -> TrafficCommandDashboard(
                                        data = state.data,
                                        onOpenSimulator = { currentRoute = "simulator" },
                                        onOpenAdvisories = { currentRoute = "advisories" },
                                        onOpenMap = { currentRoute = "map" },
                                        onPublishAdvisory = { adv -> viewModel.publishAdvisory(adv) }
                                    )

                                    // --- ROLE-SCOPED WORKSPACES ---
                                    "map" -> GisMapScreen(
                                        data = state.data,
                                        isGuestMode = false,
                                        focusedRoadRequest = focusedRoadRequest,
                                        onFocusedRoadHandled = { focusedRoadRequest = null },
                                        onNavigateToPlanning = { currentRoute = if (activeRole == UserRole.TRAFFIC_AUTHORITY) "simulator" else "plans" },
                                        onNavigateToAlerts = { currentRoute = if (activeRole == UserRole.TRAFFIC_AUTHORITY) "advisories" else "alerts" },
                                        onSubmitCitizenReport = { road, cat, desc, name, photoTag, photoBase64 ->
                                            viewModel.submitCitizenReport(road, cat, desc, name, photoTag, photoBase64)
                                        },
                                        onSubmitCitizenRating = { prop, tm, comp, ps, ts, cs, note ->
                                            viewModel.submitCitizenRating(prop, tm, comp, ps, ts, cs, note)
                                        }
                                    )
                                    "plans" -> PlanningScreen(
                                        data = state.data,
                                        viewModel = viewModel
                                    )
                                    "handover" -> ExecutionRestorationScreen(
                                        data = state.data,
                                        restorationVisionState = restorationVisionState,
                                        viewModel = viewModel,
                                        readOnlyCitizen = false
                                    )
                                    "audit_alerts" -> ContractsScreen(
                                        data = state.data,
                                        viewModel = viewModel,
                                        initialTab = 0
                                    )
                                    "audit_contracts" -> ContractsScreen(
                                        data = state.data,
                                        viewModel = viewModel,
                                        initialTab = 1
                                    )
                                    "audit_logs" -> IntelligenceAndGovernanceScreen(
                                        data = state.data,
                                        chatHistory = chatHistory,
                                        aiChatState = aiChatState,
                                        tenderAiState = tenderAiState,
                                        onAskIntelligence = { viewModel.askDigSafeIntelligence(it) },
                                        onAnalyzeTender = { viewModel.analyzeTenderText(it) },
                                        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                        onOpenRoadOnMap = { road ->
                                            focusedRoadRequest = road
                                            currentRoute = "map"
                                        },
                                        isCitizen = false
                                    )
                                    "simulator" -> TrafficSimulatorPanel(
                                        data = state.data,
                                        onSaveDraftAdvisory = { sim ->
                                            viewModel.saveDraftAdvisory(sim)
                                            currentRoute = "advisories"
                                        }
                                    )
                                    "advisories" -> PublicPortalScreen(
                                        data = state.data,
                                        onSubmitCitizenReport = { road, cat, desc, name, photoTag, photoBase64 ->
                                            viewModel.submitCitizenReport(road, cat, desc, name, photoTag, photoBase64)
                                        },
                                        onModerateCitizenReport = { report, status, resp ->
                                            viewModel.moderateCitizenReport(report, status, resp)
                                        },
                                        onPublishAdvisory = { adv ->
                                            viewModel.publishAdvisory(adv)
                                        },
                                        onSaveDraftAdvisory = { sim ->
                                            viewModel.saveDraftAdvisory(sim)
                                        },
                                        includeSimulatorTab = false
                                    )
                                    "alerts" -> PublicPortalScreen(
                                        data = state.data,
                                        onSubmitCitizenReport = { road, cat, desc, name, photoTag, photoBase64 ->
                                            viewModel.submitCitizenReport(road, cat, desc, name, photoTag, photoBase64)
                                        },
                                        onModerateCitizenReport = { report, status, resp ->
                                            viewModel.moderateCitizenReport(report, status, resp)
                                        },
                                        onPublishAdvisory = { adv ->
                                            viewModel.publishAdvisory(adv)
                                        },
                                        onSaveDraftAdvisory = { sim ->
                                            viewModel.saveDraftAdvisory(sim)
                                        }
                                    )
                                    "tools" -> OperationsMoreHub(
                                        data = state.data,
                                        viewModel = viewModel,
                                        selectedSubTab = toolsSubTab,
                                        onSelectSubTab = { toolsSubTab = it },
                                        chatHistory = chatHistory,
                                        aiChatState = aiChatState,
                                        tenderAiState = tenderAiState,
                                        restorationVisionState = restorationVisionState,
                                        onOpenRoadOnMap = { road ->
                                            focusedRoadRequest = road
                                            currentRoute = "map"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = DeepNavyDark,
                    contentColor = Color.White,
                    header = {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_digsafe_logo),
                            contentDescription = s.appName,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .padding(vertical = 12.dp)
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                ) {
                    roleTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentRoute = tab.route },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = InfraBlue,
                                unselectedIconColor = Color(0xFF94A3B8),
                                unselectedTextColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.testTag("rail_nav_${tab.route}")
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) { mainScaffold() }
            }
        } else {
            mainScaffold()
        }
    }

    if (showNotificationsSheet && readyData != null) {
        NotificationsBottomSheet(
            data = readyData,
            isCitizenOrGuest = isCitizen,
            onMarkRead = { id -> viewModel.markNotificationRead(id) },
            onOpenRoadOnMap = { road ->
                showNotificationsSheet = false
                focusedRoadRequest = road
                currentRoute = "map"
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            themeMode = themeMode,
            currentLanguage = language,
            onSelectTheme = { prefs.setThemeMode(it) },
            onSelectLanguage = { prefs.setLanguage(it) },
            onDismiss = { showSettingsSheet = false },
            activeRoleLabel = rolePillText,
            activeRoleBadgeId = activeRole.badgeId,
            onSignOut = {
                signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
            }
        )
    }
}

/**
 * Read-only Offline Demo Sandbox shell for non-Citizen roles (UTIL-01, BMC-officer-01, AUD-01, TRF-01).
 * Uses strictly in-memory sample data with ZERO Firestore reads/writes and no hardcoded passwords.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigSafeOfflineDemoShell(
    role: UserRole,
    data: DigSafeWorkspaceData,
    prefs: AppPreferences,
    themeMode: ThemeMode,
    language: AppLanguage,
    onRequestSignIn: () -> Unit
) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val roleTabs = remember(role, s) { tabsForRole(role, s) }
    val roleHome = remember(role) { homeRouteForRole(role) }
    val (roleBadgeText, roleBadgeTint) = remember(role) { roleBadgeColors(role) }

    var currentRoute by remember(role) { mutableStateOf(homeRouteForRole(role)) }
    var toolsSubTab by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var focusedRoadRequest by remember { mutableStateOf<RoadSegment?>(null) }
    var demoReadIds by remember { mutableStateOf(setOf<String>()) }

    val demoEffectiveData = remember(data, demoReadIds) {
        data.copy(notifications = data.notifications.map { n ->
            if (n.id in demoReadIds) n.copy(read = true) else n
        })
    }
    val unreadCount = remember(demoEffectiveData.notifications) {
        demoEffectiveData.notifications.count { !it.read }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showSignInHint: () -> Unit = {
        scope.launch {
            snackbarHostState.showSnackbar("Offline Demo (${role.badgeId}): Sign in with Google to save changes.")
        }
    }

    BackHandler(enabled = currentRoute != roleHome) {
        currentRoute = roleHome
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) DarkBackground else DeepNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_digsafe_logo),
                            contentDescription = "DIGSAFE",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "DIGSAFE",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = roleBadgeTint,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("offline_demo_role_badge")
                        ) {
                            Text(
                                text = roleBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BentoInk,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("topbar_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = CriticalRed, contentColor = Color.White) {
                                        Text(unreadCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = s.notificationsTitle
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("topbar_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = s.settingsTitle
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = if (isDark) 2.dp else 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                roleTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentRoute = tab.route },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("demo_bottom_nav_${tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OfflineDemoNoticeBar(
                message = "Offline Demo (${role.badgeId}) — Read-only sample data.",
                actionLabel = "SIGN IN",
                onAction = onRequestSignIn
            )
            Box(modifier = Modifier.weight(1f)) {
                when (currentRoute) {
                    "bmc_home" -> BmcCommandDashboard(
                        data = demoEffectiveData,
                        onOpenApprovals = { currentRoute = "plans" },
                        onOpenMap = { currentRoute = "map" },
                        onOpenQc = {
                            toolsSubTab = 0
                            currentRoute = "tools"
                        },
                        onOpenRoadOnMap = { road ->
                            focusedRoadRequest = road
                            currentRoute = "map"
                        }
                    )
                    "utility_home" -> UtilityOpsDashboard(
                        data = demoEffectiveData,
                        onOpenProposals = { currentRoute = "plans" },
                        onOpenPipeMap = { currentRoute = "map" },
                        onOpenHandover = { currentRoute = "handover" }
                    )
                    "auditor_home" -> AuditorDashboard(
                        data = demoEffectiveData,
                        onOpenAlerts = { currentRoute = "audit_alerts" },
                        onOpenContracts = { currentRoute = "audit_contracts" },
                        onOpenLogs = { currentRoute = "audit_logs" }
                    )
                    "traffic_home" -> TrafficCommandDashboard(
                        data = demoEffectiveData,
                        onOpenSimulator = { currentRoute = "simulator" },
                        onOpenAdvisories = { currentRoute = "advisories" },
                        onOpenMap = { currentRoute = "map" },
                        onPublishAdvisory = { showSignInHint() }
                    )
                    "map" -> GisMapScreen(
                        data = demoEffectiveData,
                        isGuestMode = true,
                        focusedRoadRequest = focusedRoadRequest,
                        onFocusedRoadHandled = { focusedRoadRequest = null },
                        onNavigateToPlanning = { currentRoute = if (role == UserRole.TRAFFIC_AUTHORITY) "simulator" else "plans" },
                        onNavigateToAlerts = { currentRoute = if (role == UserRole.TRAFFIC_AUTHORITY) "advisories" else "alerts" },
                        onRequestSignIn = onRequestSignIn
                    )
                    "plans" -> PlanningScreen(
                        data = demoEffectiveData,
                        viewModel = null,
                        isGuestMode = true,
                        onRequestSignIn = onRequestSignIn
                    )
                    "handover" -> ExecutionRestorationScreen(
                        data = demoEffectiveData,
                        viewModel = null,
                        readOnlyCitizen = false,
                        isGuestMode = true,
                        onRequestSignIn = onRequestSignIn
                    )
                    "audit_alerts" -> ContractsScreen(
                        data = demoEffectiveData,
                        viewModel = null,
                        initialTab = 0,
                        isOfflineDemo = true,
                        onRequestSignIn = onRequestSignIn
                    )
                    "audit_contracts" -> ContractsScreen(
                        data = demoEffectiveData,
                        viewModel = null,
                        initialTab = 1,
                        isOfflineDemo = true,
                        onRequestSignIn = onRequestSignIn
                    )
                    "audit_logs" -> IntelligenceAndGovernanceScreen(
                        data = demoEffectiveData,
                        chatHistory = emptyList(),
                        aiChatState = com.example.viewmodel.AiStreamState.Idle,
                        tenderAiState = com.example.viewmodel.TenderAiState.Idle,
                        onAskIntelligence = { showSignInHint() },
                        onAnalyzeTender = { showSignInHint() },
                        onMarkNotificationRead = { id -> demoReadIds = demoReadIds + id },
                        onOpenRoadOnMap = { road ->
                            focusedRoadRequest = road
                            currentRoute = "map"
                        },
                        isCitizen = false
                    )
                    "simulator" -> TrafficSimulatorPanel(
                        data = demoEffectiveData,
                        onSaveDraftAdvisory = { showSignInHint() }
                    )
                    "advisories", "alerts" -> PublicPortalScreen(
                        data = demoEffectiveData,
                        isGuestMode = true,
                        onRequestSignIn = onRequestSignIn,
                        onSubmitCitizenReport = { _, _, _, _, _, _ -> showSignInHint() },
                        onModerateCitizenReport = { _, _, _ -> showSignInHint() },
                        onPublishAdvisory = { showSignInHint() },
                        onSaveDraftAdvisory = { showSignInHint() },
                        includeSimulatorTab = currentRoute != "advisories"
                    )
                    "tools" -> DemoMoreHub(
                        data = demoEffectiveData,
                        selectedSubTab = toolsSubTab,
                        onSelectSubTab = { toolsSubTab = it },
                        onRequestSignIn = onRequestSignIn,
                        onMarkNotificationRead = { id -> demoReadIds = demoReadIds + id },
                        onOpenRoadOnMap = { road ->
                            focusedRoadRequest = road
                            currentRoute = "map"
                        },
                        onHint = showSignInHint
                    )
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            data = demoEffectiveData,
            isCitizenOrGuest = false,
            onMarkRead = { id -> demoReadIds = demoReadIds + id },
            onOpenRoadOnMap = { road ->
                showNotificationsSheet = false
                focusedRoadRequest = road
                currentRoute = "map"
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            themeMode = themeMode,
            currentLanguage = language,
            onSelectTheme = { prefs.setThemeMode(it) },
            onSelectLanguage = { prefs.setLanguage(it) },
            onDismiss = { showSettingsSheet = false },
            activeRoleLabel = role.shortLabel,
            activeRoleBadgeId = role.badgeId,
            onSignIn = onRequestSignIn
        )
    }
}

@Composable
private fun DemoMoreHub(
    data: DigSafeWorkspaceData,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onRequestSignIn: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenRoadOnMap: (RoadSegment) -> Unit,
    onHint: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                HubSegmentChip("Field QC", Icons.Default.Engineering, selectedSubTab == 0, Modifier.weight(1f)) { onSelectSubTab(0) }
                HubSegmentChip("Contracts", Icons.Default.AccountBalanceWallet, selectedSubTab == 1, Modifier.weight(1f)) { onSelectSubTab(1) }
                HubSegmentChip("Traffic", Icons.Default.Traffic, selectedSubTab == 2, Modifier.weight(1f)) { onSelectSubTab(2) }
                HubSegmentChip("Logs", Icons.Default.HistoryEdu, selectedSubTab == 3, Modifier.weight(1f)) { onSelectSubTab(3) }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (selectedSubTab) {
                0 -> ExecutionRestorationScreen(
                    data = data,
                    viewModel = null,
                    readOnlyCitizen = false,
                    isGuestMode = true,
                    onRequestSignIn = onRequestSignIn
                )
                1 -> ContractsScreen(
                    data = data,
                    viewModel = null,
                    isOfflineDemo = true,
                    onRequestSignIn = onRequestSignIn
                )
                2 -> TrafficSimulatorPanel(
                    data = data,
                    onSaveDraftAdvisory = { onHint() }
                )
                else -> IntelligenceAndGovernanceScreen(
                    data = data,
                    chatHistory = emptyList(),
                    aiChatState = com.example.viewmodel.AiStreamState.Idle,
                    tenderAiState = com.example.viewmodel.TenderAiState.Idle,
                    onAskIntelligence = { onHint() },
                    onAnalyzeTender = { onHint() },
                    onMarkNotificationRead = onMarkNotificationRead,
                    onOpenRoadOnMap = onOpenRoadOnMap,
                    isCitizen = false
                )
            }
        }
    }
}

/**
 * Cleanly bifurcated "More" Hub so bottom navigation stays spacious (4 tabs)
 * while Field QC, Contracts/Audit, and Gemini AI remain 1 tap away.
 * Audit Log is completely hidden for Citizens.
 */
@Composable
private fun OperationsMoreHub(
    data: DigSafeWorkspaceData,
    viewModel: DigSafeViewModel,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    chatHistory: List<com.example.viewmodel.ChatTurn>,
    aiChatState: com.example.viewmodel.AiStreamState,
    tenderAiState: com.example.viewmodel.TenderAiState,
    restorationVisionState: com.example.viewmodel.RestorationVisionState,
    onOpenRoadOnMap: (RoadSegment) -> Unit
) {
    if (data.activeRole == UserRole.CITIZEN) {
        var citizenTab by remember { mutableIntStateOf(0) } // 0 = Quality Score, 1 = Assistant (No Audit Log!)
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    HubSegmentChip("Quality Score", Icons.Default.Verified, citizenTab == 0, Modifier.weight(1f)) {
                        citizenTab = 0
                    }
                    HubSegmentChip("Assistant", Icons.Default.AutoAwesome, citizenTab == 1, Modifier.weight(1f)) {
                        citizenTab = 1
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                if (citizenTab == 0) {
                    ExecutionRestorationScreen(
                        data = data,
                        restorationVisionState = restorationVisionState,
                        viewModel = null,
                        readOnlyCitizen = true,
                        onSubmitCitizenRating = { prop, tm, comp, ps, ts, cs, note ->
                            viewModel.submitCitizenRating(prop, tm, comp, ps, ts, cs, note)
                        }
                    )
                } else {
                    IntelligenceAndGovernanceScreen(
                        data = data,
                        chatHistory = chatHistory,
                        aiChatState = aiChatState,
                        tenderAiState = tenderAiState,
                        onAskIntelligence = { viewModel.askDigSafeIntelligence(it) },
                        onAnalyzeTender = { viewModel.analyzeTenderText(it) },
                        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                        onOpenRoadOnMap = onOpenRoadOnMap,
                        isCitizen = true
                    )
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                HubSegmentChip("Field QC", Icons.Default.Engineering, selectedSubTab == 0, Modifier.weight(1f)) { onSelectSubTab(0) }
                HubSegmentChip("Contracts", Icons.Default.AccountBalanceWallet, selectedSubTab == 1, Modifier.weight(1f)) { onSelectSubTab(1) }
                HubSegmentChip("Traffic", Icons.Default.Traffic, selectedSubTab == 2, Modifier.weight(1f)) { onSelectSubTab(2) }
                HubSegmentChip("Logs", Icons.Default.HistoryEdu, selectedSubTab == 3, Modifier.weight(1f)) { onSelectSubTab(3) }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedSubTab) {
                0 -> ExecutionRestorationScreen(
                    data = data,
                    restorationVisionState = restorationVisionState,
                    viewModel = viewModel,
                    readOnlyCitizen = false
                )
                1 -> ContractsScreen(
                    data = data,
                    viewModel = viewModel
                )
                2 -> TrafficSimulatorPanel(
                    data = data,
                    onSaveDraftAdvisory = { sim ->
                        viewModel.saveDraftAdvisory(sim)
                    }
                )
                else -> IntelligenceAndGovernanceScreen(
                    data = data,
                    chatHistory = chatHistory,
                    aiChatState = aiChatState,
                    tenderAiState = tenderAiState,
                    onAskIntelligence = { viewModel.askDigSafeIntelligence(it) },
                    onAnalyzeTender = { viewModel.analyzeTenderText(it) },
                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                    onOpenRoadOnMap = onOpenRoadOnMap,
                    isCitizen = false
                )
            }
        }
    }
}

@Composable
private fun HubSegmentChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoadingWorkspaceView(seedingInProgress: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (seedingInProgress) "Loading Mumbai Corridor Maps..." else "Syncing Workspace...",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun ErrorWorkspaceView(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CriticalRed.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(Icons.Default.CloudOff, contentDescription = null, tint = CriticalRed, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(10.dp))
                Text("Sync Error", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sync_retry_button")
                    ) {
                        Text("Retry Sync")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sync_signout_button")
                    ) {
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}
