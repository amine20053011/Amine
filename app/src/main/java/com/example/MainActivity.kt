package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.Prediction
import com.example.data.TipsRepository
import com.example.data.UiState
import com.example.ui.components.BrandTopBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.TipDetailBottomSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VipScreen
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.StadiumNightBg
import com.example.ui.theme.StatusLost
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TipsByAmineTheme
import com.example.viewmodel.TipsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.nav_today, Icons.Rounded.SportsSoccer, Icons.Outlined.SportsSoccer, "nav_today"),
    VIP(R.string.nav_vip, Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium, "nav_vip"),
    HISTORY(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    ADMIN(R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TipsByAmineTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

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
            AuthenticatedApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TipsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                TipsViewModel(
                    currentUserId = currentUserId,
                    repository = TipsRepository(db)
                )
            }
        }
    )

    val publicState by viewModel.publicPredictionsState.collectAsStateWithLifecycle()
    val vipState by viewModel.vipPredictionsState.collectAsStateWithLifecycle()
    val usersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val isVipEnabled by viewModel.isVipEnabled.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val settings = (settingsState as? UiState.Success)?.data

    var activeTab by remember { mutableStateOf(AppTab.TODAY) }
    var selectedPrediction by remember { mutableStateOf<Prediction?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (activeTab != AppTab.TODAY) {
        BackHandler { activeTab = AppTab.TODAY }
    }

    val tabs = remember(viewModel.isAdmin) {
        if (viewModel.isAdmin) AppTab.entries
        else listOf(AppTab.TODAY, AppTab.VIP, AppTab.HISTORY)
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = PitchSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(stringResource(R.string.sign_out)) },
            text = { Text("هل تريد تسجيل الخروج من حسابك في Tips By Amine؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOutUser(credentialManager, scope)
                    }
                ) {
                    Text(stringResource(R.string.sign_out), color = StatusLost)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        )
    }

    if (selectedPrediction != null) {
        val copiedMessage = stringResource(R.string.copied_snackbar)
        TipDetailBottomSheet(
            prediction = selectedPrediction!!,
            onDismiss = { selectedPrediction = null },
            onCopied = { viewModel.emitMessage(copiedMessage) }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumNightBg)
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = StadiumNightBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = PitchSurface,
                        tonalElevation = 0.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = activeTab == tab
                            val isVipOrAdmin = tab == AppTab.VIP || tab == AppTab.ADMIN
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (isVipOrAdmin) GoldShimmer else EmeraldBright,
                                    selectedTextColor = if (isVipOrAdmin) GoldShimmer else EmeraldBright,
                                    indicatorColor = EmeraldDeep,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = PitchSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        tabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldShimmer,
                                    selectedTextColor = GoldShimmer,
                                    indicatorColor = EmeraldDeep,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BrandTopBar(
                        isAdmin = viewModel.isAdmin,
                        isVip = isVipEnabled,
                        onSignOutClick = { showSignOutDialog = true }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (activeTab) {
                            AppTab.TODAY -> TodayScreen(
                                predictionsState = publicState,
                                settings = settings,
                                onPredictionClick = { selectedPrediction = it }
                            )
                            AppTab.VIP -> VipScreen(
                                isVipAllowed = isVipEnabled,
                                vipPredictionsState = vipState,
                                settings = settings,
                                onPredictionClick = { selectedPrediction = it },
                                onShowMessage = { viewModel.emitMessage(it) }
                            )
                            AppTab.HISTORY -> HistoryScreen(
                                publicState = publicState,
                                vipState = vipState,
                                isVipAllowed = isVipEnabled,
                                onPredictionClick = { selectedPrediction = it }
                            )
                            AppTab.ADMIN -> {
                                if (viewModel.isAdmin) {
                                    AdminScreen(
                                        publicState = publicState,
                                        vipState = vipState,
                                        usersState = usersState,
                                        settings = settings,
                                        isBusy = isBusy,
                                        onSubmitPrediction = { input, done ->
                                            viewModel.submitPrediction(input, done)
                                        },
                                        onUpdateStatus = { tip, st -> viewModel.updateStatus(tip, st) },
                                        onDeletePrediction = { tip -> viewModel.deletePrediction(tip) },
                                        onToggleVip = { user, enabled -> viewModel.toggleUserVip(user, enabled) },
                                        onSaveSettings = { url, label, vipMsg, banner ->
                                            viewModel.saveSettings(url, label, vipMsg, banner)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
