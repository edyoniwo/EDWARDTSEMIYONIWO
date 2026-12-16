package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.CampusRepository
import com.example.model.ApiClientRecord
import com.example.model.CourseRecord
import com.example.model.SecurityEventRecord
import com.example.model.StudentRecord
import com.example.model.TuitionInvoice
import com.example.model.UserProfile
import com.example.security.DevicePostureAuditor
import com.example.security.configureAppCheck
import com.example.ui.CampusViewModel
import com.example.ui.TranslatorViewModel
import com.example.ui.UiState
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.ApiGatewayScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SetupGuideSheet
import com.example.ui.screens.TranslatorScreen
import com.example.ui.theme.CampusCoreTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAccent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CampusCoreTheme {
                AppContent(
                    onUpdateFlagSecure = { enabled ->
                        if (enabled) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                )
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun rememberNetworkConnected(): Boolean {
    val context = LocalContext.current
    val cm = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var isConnected by remember {
        mutableStateOf(
            runCatching {
                val active = cm.activeNetwork
                val caps = cm.getNetworkCapabilities(active)
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }.getOrDefault(true)
        )
    }
    DisposableEffect(cm) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isConnected = true
            }

            override fun onLost(network: Network) {
                val active = cm.activeNetwork
                val caps = cm.getNetworkCapabilities(active)
                isConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
        onDispose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }
    return isConnected
}

@Composable
fun AppContent(
    onUpdateFlagSecure: (Boolean) -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        LaunchedEffect(Unit) {
            onUpdateFlagSecure(false)
        }
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            CampusWorkspace(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                onUpdateFlagSecure = onUpdateFlagSecure
            )
        }
    }
}

private data class NavDestinationItem(
    val index: Int,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampusWorkspace(
    currentUserId: String,
    userEmail: String,
    onUpdateFlagSecure: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val isOnline = rememberNetworkConnected()

    val viewModel: CampusViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = CampusRepository.createConfiguredFirestore(app)
                CampusViewModel(
                    repository = CampusRepository(db),
                    currentUserId = currentUserId,
                    postureAuditor = DevicePostureAuditor(app)
                )
            }
        }
    )

    val translatorViewModel: TranslatorViewModel = viewModel(
        key = "translator_$currentUserId"
    )
    val translatorState by translatorViewModel.uiState.collectAsStateWithLifecycle()
    val translatorHistory by translatorViewModel.history.collectAsStateWithLifecycle()

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val studentsState by viewModel.students.collectAsStateWithLifecycle()
    val coursesState by viewModel.courses.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoices.collectAsStateWithLifecycle()
    val apiClientsState by viewModel.apiClients.collectAsStateWithLifecycle()
    val securityEventsState by viewModel.securityEvents.collectAsStateWithLifecycle()

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val latestIssuedSecret by viewModel.latestIssuedSecret.collectAsStateWithLifecycle()
    val probeResult by viewModel.probeResult.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()
    val devicePosture by viewModel.devicePosture.collectAsStateWithLifecycle()
    var localSnackbarNote by remember { mutableStateOf<String?>(null) }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val students: List<StudentRecord> = (studentsState as? UiState.Success)?.data.orEmpty()
    val courses: List<CourseRecord> = (coursesState as? UiState.Success)?.data.orEmpty()
    val invoices: List<TuitionInvoice> = (invoicesState as? UiState.Success)?.data.orEmpty()
    val apiClients: List<ApiClientRecord> = (apiClientsState as? UiState.Success)?.data.orEmpty()
    val securityEvents: List<SecurityEventRecord> = (securityEventsState as? UiState.Success)?.data.orEmpty()

    val flagSecureEnabled = profile?.flagSecureEnabled ?: true
    LaunchedEffect(flagSecureEnabled) {
        viewModel.refreshPosture(flagSecureEnabled)
        onUpdateFlagSecure(flagSecureEnabled)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner, localSnackbarNote) {
        val msg = statusBanner ?: localSnackbarNote ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        if (statusBanner != null) viewModel.dismissBanner()
        if (localSnackbarNote != null) localSnackbarNote = null
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSetupGuide by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showSetupGuide || selectedTab != 0) {
        if (showSetupGuide) {
            showSetupGuide = false
        } else if (selectedTab != 0) {
            selectedTab = 0
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(0, R.string.nav_overview, Icons.Rounded.Dashboard, "nav_overview"),
            NavDestinationItem(1, R.string.nav_academics, Icons.Rounded.School, "nav_academics"),
            NavDestinationItem(2, R.string.nav_payments, Icons.Rounded.Payments, "nav_payments"),
            NavDestinationItem(3, R.string.nav_api, Icons.Rounded.Api, "nav_api"),
            NavDestinationItem(4, R.string.nav_security, Icons.Rounded.Security, "nav_security")
        )
    }
    val railDestinations = remember(destinations) {
        destinations + NavDestinationItem(5, R.string.nav_translator, Icons.Rounded.Translate, "nav_translator")
    }

    val isInitialLoading = studentsState is UiState.Loading && coursesState is UiState.Loading && profileState is UiState.Loading

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val isWideLayout = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    header = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = stringResource(R.string.cd_campus_emblem),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "CC",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    Spacer(modifier = Modifier.weight(0.2f))
                    railDestinations.forEach { item ->
                        NavigationRailItem(
                            selected = selectedTab == item.index,
                            onClick = { selectedTab = item.index },
                            icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                            label = { Text(stringResource(item.labelRes)) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Column {
                                Text(
                                    text = profile?.institutionName ?: stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Founder: EDWARD TSEMI YONIWO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOnline) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(if (isOnline) R.string.status_online_sync else R.string.status_offline_cache),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = { selectedTab = 5 },
                                modifier = Modifier.testTag("topbar_translate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = stringResource(R.string.action_open_translator),
                                    tint = if (selectedTab == 5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { showSetupGuide = true },
                                modifier = Modifier.testTag("topbar_setup_guide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(R.string.action_setup_guide)
                                )
                            }
                            IconButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier.testTag("topbar_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.action_sign_out)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            destinations.forEach { item ->
                                NavigationBarItem(
                                    selected = selectedTab == item.index,
                                    onClick = { selectedTab = item.index },
                                    icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1360.dp)
                    ) {
                        if (isInitialLoading) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.size(12.dp))
                                Text(
                                    text = "Syncing encrypted campus records...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            when (selectedTab) {
                                0 -> OverviewScreen(
                                    profile = profile,
                                    students = students,
                                    courses = courses,
                                    invoices = invoices,
                                    apiClients = apiClients,
                                    securityEvents = securityEvents,
                                    posture = devicePosture,
                                    isWideLayout = isWideLayout,
                                    onSeedStarterCampus = { viewModel.seedStarterCampus() },
                                    onOpenSetupGuide = { showSetupGuide = true },
                                    onNavigateToTab = { selectedTab = it }
                                )
                                1 -> AcademicsScreen(
                                    students = students,
                                    courses = courses,
                                    isWideLayout = isWideLayout,
                                    onAddStudent = { code, name, dept, level, gpa, att, status, advisor, plat ->
                                        viewModel.addStudent(code, name, dept, level, gpa, att, status, advisor, plat)
                                    },
                                    onBumpAttendance = { stu, delta -> viewModel.bumpStudentAttendance(stu, delta) },
                                    onDeleteStudent = { stu -> viewModel.removeStudent(stu) },
                                    onAddCourse = { code, title, inst, slot, room, enr, cap, status ->
                                        viewModel.addCourse(code, title, inst, slot, room, enr, cap, status)
                                    },
                                    onAdjustCourseAttendance = { crs, delta ->
                                        viewModel.adjustCourseAttendance(crs, delta)
                                    }
                                )
                                2 -> PaymentsScreen(
                                    invoices = invoices,
                                    students = students,
                                    isWideLayout = isWideLayout,
                                    onCreateInvoice = { invNum, stu, cat, amountCents, curr, due ->
                                        viewModel.createInvoice(invNum, stu, cat, amountCents, curr, due)
                                    },
                                    onRecordPayment = { inv, payCents, channel ->
                                        viewModel.payInvoice(inv, payCents, channel)
                                    },
                                    onVoidInvoice = { inv ->
                                        viewModel.voidInvoice(inv)
                                    }
                                )
                                3 -> ApiGatewayScreen(
                                    apiClients = apiClients,
                                    endpointSpecs = viewModel.endpointSpecs,
                                    probeResult = probeResult,
                                    isProbing = isProbing,
                                    issuedSecret = latestIssuedSecret,
                                    isWideLayout = isWideLayout,
                                    onRunTlsProbe = { viewModel.runTlsSecurityProbe() },
                                    onIssueClient = { name, platform, scopes, rpm ->
                                        viewModel.issueApiClient(name, platform, scopes, rpm)
                                    },
                                    onRevokeClient = { client -> viewModel.revokeApiClient(client) },
                                    onDismissIssuedSecret = { viewModel.dismissIssuedSecret() }
                                )
                                4 -> SecurityScreen(
                                    profile = profile,
                                    posture = devicePosture,
                                    securityEvents = securityEvents,
                                    isWideLayout = isWideLayout,
                                    onUpdateSecuritySettings = { inst, posture, flag ->
                                        viewModel.updateSecuritySettings(inst, posture, flag)
                                    },
                                    onInspectPayload = { payload -> viewModel.inspectAndTestPayload(payload) },
                                    onTestAntiReplay = { viewModel.testAntiReplayProtection() }
                                )
                                else -> TranslatorScreen(
                                    uiState = translatorState,
                                    history = translatorHistory,
                                    sourceLanguages = translatorViewModel.sourceLanguages,
                                    targetLanguages = translatorViewModel.targetLanguages,
                                    quickTemplates = translatorViewModel.quickTemplates,
                                    isOnline = isOnline,
                                    isWideLayout = isWideLayout,
                                    onTranslate = { txt, src, dst ->
                                        translatorViewModel.translate(txt, src, dst)
                                    },
                                    onReset = { translatorViewModel.reset() },
                                    onCopyFeedback = { note -> localSnackbarNote = note }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetupGuide) {
        SetupGuideSheet(
            isOnline = isOnline,
            databaseId = databaseId,
            onDismiss = { showSetupGuide = false }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out of CampusCore") },
            text = {
                Text(
                    text = "Signed in as ${userEmail.ifBlank { profile?.email ?: "Verified Operator" }}. Cached offline records remain protected on device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                ) {
                    Text(stringResource(R.string.action_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            }
        )
    }
}
