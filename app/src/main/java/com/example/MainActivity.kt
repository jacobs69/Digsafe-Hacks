package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DigSafeAiRepository
import com.example.data.DigSafeRepository
import com.example.data.DigSafeSeedData
import com.example.data.UserRole
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.RoleSwitcherBottomSheet
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData
import com.example.viewmodel.WorkspaceState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class MobileNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MOBILE_TABS = listOf(
    MobileNavTab("map", "Map", Icons.Filled.Map, Icons.Outlined.Map),
    MobileNavTab("plans", "Plans", Icons.Filled.Assignment, Icons.Outlined.Assignment),
    MobileNavTab("alerts", "Updates", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsNone),
    MobileNavTab("tools", "More", Icons.Filled.GridView, Icons.Outlined.GridView)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // MUST execute before any Firebase SDK call or ViewModel initialization
        configureAppCheck(this, intent)

        setContent {
            DigSafeTheme {
                DigSafeRootApp()
            }
        }
    }
}

@Composable
private fun DigSafeRootApp() {
    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isGuestMode by remember { mutableStateOf(false) }
    var preferredLoginRole by remember { mutableStateOf<UserRole?>(null) }

    val currentUser = authUser
    when {
        currentUser != null -> {
            // Reset guest flag once authenticated
            LaunchedEffect(currentUser.uid) { isGuestMode = false }
            key(currentUser.uid) {
                val context = LocalContext.current
                val appContext = context.applicationContext
                val viewModel: DigSafeViewModel = viewModel(
                    key = currentUser.uid,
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
                DigSafeAuthenticatedShell(viewModel = viewModel)
            }
        }
        isGuestMode -> {
            val guestData = remember { DigSafeSeedData.buildGuestWorkspaceData() }
            DigSafeGuestShell(
                data = guestData,
                onRequestSignIn = { isGuestMode = false }
            )
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { chosenRole ->
                    preferredLoginRole = chosenRole
                    isGuestMode = false
                },
                onContinueAsGuest = {
                    isGuestMode = true
                }
            )
        }
    }
}

/**
 * Clean read-only Guest Mode shell (zero Firestore calls) with identical 4-tab mobile navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigSafeGuestShell(
    data: DigSafeWorkspaceData,
    onRequestSignIn: () -> Unit
) {
    var currentRoute by remember { mutableStateOf("map") }

    BackHandler(enabled = currentRoute != "map") {
        currentRoute = "map"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = "DigSafe",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Mumbai Western Line • Guest Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF93C5FD)
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = InfraBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .heightIn(min = 36.dp)
                            .testTag("guest_sign_in_btn")
                    ) {
                        Text("Sign In", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                MOBILE_TABS.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentRoute = tab.route },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = InfraBlue,
                            selectedTextColor = InfraBlue,
                            indicatorColor = InfraBlueLight,
                            unselectedIconColor = SlateMuted,
                            unselectedTextColor = SlateMuted
                        ),
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("bottom_nav_${tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRoute) {
                "map" -> GisMapScreen(
                    data = data,
                    isGuestMode = true,
                    onNavigateToPlanning = { currentRoute = "plans" },
                    onNavigateToAlerts = { currentRoute = "alerts" },
                    onRequestSignIn = onRequestSignIn
                )
                "plans" -> PlanningScreen(
                    data = data,
                    viewModel = null,
                    isGuestMode = true,
                    onRequestSignIn = onRequestSignIn
                )
                "alerts" -> PublicPortalScreen(
                    data = data,
                    isGuestMode = true,
                    onRequestSignIn = onRequestSignIn,
                    onSubmitCitizenReport = { _, _, _, _ -> onRequestSignIn() },
                    onModerateCitizenReport = { _, _, _ -> onRequestSignIn() },
                    onPublishAdvisory = { onRequestSignIn() }
                )
                "tools" -> GuestMoreHub(onRequestSignIn = onRequestSignIn)
            }
        }
    }
}

@Composable
private fun GuestMoreHub(onRequestSignIn: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            text = "Unlock Full Workspace",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = DeepNavy
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SlateBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                HubBullet(Icons.Default.People, TealAccent, "Citizen Login", "Report damaged roads & track restoration status")
                HubBullet(Icons.Default.ElectricalServices, InfraBlue, "Utility Company Login", "Submit pre-plan docs & propose pipeline works")
                HubBullet(Icons.Default.AccountBalance, WarningAmber, "BMC Official Login", "Approve plans, sync overlaps, audit bills & ask Gemini AI")
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onRequestSignIn,
                    colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign In with Google")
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
            Text(title, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigSafeAuthenticatedShell(
    viewModel: DigSafeViewModel
) {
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

    // Homepage is ALWAYS the Mumbai Western Line Pipeline Map!
    var currentRoute by remember { mutableStateOf("map") }
    var toolsSubTab by remember { mutableIntStateOf(0) } // 0 = Field QC, 1 = Contracts, 2 = AI & Logs
    var showRoleSwitcher by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = currentRoute != "map") {
        currentRoute = "map"
    }

    val readyData = (workspaceState as? WorkspaceState.Ready)?.data
    val activeRole = readyData?.activeRole ?: UserRole.MUNICIPAL_AUTHORITY
    val unreadCount = readyData?.unreadNotifications ?: 0
    val rolePillText = when (activeRole) {
        UserRole.CITIZEN -> "Citizen"
        UserRole.UTILITY_COMPANY -> "Company"
        UserRole.MUNICIPAL_AUTHORITY, UserRole.SUPER_ADMIN -> "BMC"
        UserRole.AUDITOR -> "Auditor"
        UserRole.TRAFFIC_AUTHORITY -> "Traffic"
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
                            containerColor = DeepNavy,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Column {
                                Text(
                                    text = when (currentRoute) {
                                        "map" -> "DigSafe • Western Line"
                                        "plans" -> "Workflow & Plans"
                                        "alerts" -> "Citizen Updates"
                                        else -> if (activeRole == UserRole.CITIZEN) "DigSafe AI & Alerts" else "Operations Hub"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Mumbai Western Line • $rolePillText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93C5FD),
                                    maxLines = 1
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    toolsSubTab = 2
                                    currentRoute = "tools"
                                },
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
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                }
                            }
                            Surface(
                                color = Color(0xFF1E3A5F),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .clickable { showRoleSwitcher = true }
                                    .testTag("topbar_role_switcher")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.SwitchAccount,
                                        contentDescription = "Switch role",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(rolePillText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MOBILE_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentRoute = tab.route },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = InfraBlue,
                                        selectedTextColor = InfraBlue,
                                        indicatorColor = InfraBlueLight,
                                        unselectedIconColor = SlateMuted,
                                        unselectedTextColor = SlateMuted
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("bottom_nav_${tab.route}")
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
                    when (val state = workspaceState) {
                        is WorkspaceState.Loading -> LoadingWorkspaceView(seedingInProgress)
                        is WorkspaceState.Error -> ErrorWorkspaceView(
                            message = state.message,
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                        is WorkspaceState.Ready -> {
                            if (seedingInProgress && state.data.roads.isEmpty()) {
                                LoadingWorkspaceView(seedingInProgress = true)
                            } else {
                                when (currentRoute) {
                                    "map" -> GisMapScreen(
                                        data = state.data,
                                        isGuestMode = false,
                                        onNavigateToPlanning = { currentRoute = "plans" },
                                        onNavigateToAlerts = { currentRoute = "alerts" }
                                    )
                                    "plans" -> PlanningScreen(
                                        data = state.data,
                                        viewModel = viewModel
                                    )
                                    "alerts" -> PublicPortalScreen(
                                        data = state.data,
                                        onSubmitCitizenReport = { road, cat, desc, name ->
                                            viewModel.submitCitizenReport(road, cat, desc, name)
                                        },
                                        onModerateCitizenReport = { report, status, resp ->
                                            viewModel.moderateCitizenReport(report, status, resp)
                                        },
                                        onPublishAdvisory = { adv ->
                                            viewModel.publishAdvisory(adv)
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
                                        visionAiState = visionAiState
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
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = "DigSafe",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.padding(vertical = 12.dp).size(28.dp)
                        )
                    }
                ) {
                    MOBILE_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentRoute = tab.route },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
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

    if (showRoleSwitcher) {
        RoleSwitcherBottomSheet(
            activeRole = activeRole,
            onSelectRole = { role -> viewModel.switchRole(role) },
            onDismiss = { showRoleSwitcher = false },
            onSignOut = { signOutUser(credentialManager, scope) }
        )
    }
}

/**
 * Cleanly bifurcated "More" Hub so bottom navigation stays spacious (4 tabs)
 * while Field QC, Contracts/Audit, and Gemini AI remain 1 tap away.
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
    visionAiState: com.example.viewmodel.AiStreamState
) {
    if (data.activeRole == UserRole.CITIZEN) {
        // Citizens get direct access to Ask AI & Alerts without restricted BMC tabs
        IntelligenceAndGovernanceScreen(
            data = data,
            chatHistory = chatHistory,
            aiChatState = aiChatState,
            tenderAiState = tenderAiState,
            onAskIntelligence = { viewModel.askDigSafeIntelligence(it) },
            onAnalyzeTender = { viewModel.analyzeTenderText(it) },
            onMarkNotificationRead = { viewModel.markNotificationRead(it) }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Crisp Segmented Pill Selector at top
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
                HubSegmentChip("Field QC", Icons.Default.Engineering, selectedSubTab == 0, Modifier.weight(1f)) { onSelectSubTab(0) }
                HubSegmentChip("Contracts", Icons.Default.AccountBalanceWallet, selectedSubTab == 1, Modifier.weight(1f)) { onSelectSubTab(1) }
                HubSegmentChip("AI & Logs", Icons.Default.AutoAwesome, selectedSubTab == 2, Modifier.weight(1f)) { onSelectSubTab(2) }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedSubTab) {
                0 -> ExecutionRestorationScreen(
                    data = data,
                    visionAiState = visionAiState,
                    viewModel = viewModel
                )
                1 -> ContractsScreen(
                    data = data,
                    viewModel = viewModel
                )
                else -> IntelligenceAndGovernanceScreen(
                    data = data,
                    chatHistory = chatHistory,
                    aiChatState = aiChatState,
                    tenderAiState = tenderAiState,
                    onAskIntelligence = { viewModel.askDigSafeIntelligence(it) },
                    onAnalyzeTender = { viewModel.analyzeTenderText(it) },
                    onMarkNotificationRead = { viewModel.markNotificationRead(it) }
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
        color = if (selected) DeepNavy else GovSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(42.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF38BDF8) else SlateMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) Color.White else DeepNavy,
                maxLines = 1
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
            CircularProgressIndicator(color = InfraBlue)
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (seedingInProgress) "Loading Mumbai Western Line Map..." else "Syncing Workspace...",
                style = MaterialTheme.typography.titleSmall,
                color = DeepNavy
            )
        }
    }
}

@Composable
private fun ErrorWorkspaceView(
    message: String,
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
                Text("Sync Error", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                Spacer(Modifier.height(6.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onSignOut) { Text("Sign Out & Retry") }
            }
        }
    }
}
