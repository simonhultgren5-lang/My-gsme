package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.VaultDraft
import com.example.data.repository.KnowledgeVaultRepository
import com.example.ui.components.QuickLogComposerSheet
import com.example.ui.screens.AnalystScreen
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.GrindLabScreen
import com.example.ui.screens.SystemsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.EmberforgeTheme
import com.example.ui.theme.ForgeObsidian
import com.example.ui.viewmodels.AiAnalystViewModel
import com.example.ui.viewmodels.GrindLabViewModel
import com.example.ui.viewmodels.KnowledgeVaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class ForgeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val defaultPhase: KnowledgePhase,
    val defaultCategory: KnowledgeCategory
) {
    CODEX("Codex", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_codex", KnowledgePhase.CONCEPT, KnowledgeCategory.FRAMEWORK),
    SYSTEMS("Systems", Icons.Rounded.Category, Icons.Outlined.Category, "nav_systems", KnowledgePhase.MID, KnowledgeCategory.LOOT),
    GRIND("Grind Lab", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_grind", KnowledgePhase.ENDGAME, KnowledgeCategory.GRIND),
    ANALYST("Analyst", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_analyst", KnowledgePhase.CONCEPT, KnowledgeCategory.PROMPT_LOG),
    VAULT("Vault", Icons.Rounded.LibraryBooks, Icons.Outlined.LibraryBooks, "nav_vault", KnowledgePhase.CONCEPT, KnowledgeCategory.FRAMEWORK)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Dark edge-to-edge system bars matching ForgeObsidian
        val darkScrim = ForgeObsidian.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim)
        )

        setContent {
            EmberforgeTheme {
                EmberforgeAppRoot()
            }
        }
    }
}

@Composable
private fun EmberforgeAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val grindLabVm: GrindLabViewModel = viewModel(key = "grind_global")
    val analystVm: AiAnalystViewModel = viewModel(key = "analyst_global")

    var activeTab by remember { mutableStateOf(ForgeTab.CODEX) }
    var inArena by remember { mutableStateOf(false) }
    var pendingDraft by remember { mutableStateOf<VaultDraft?>(null) }
    var quickComposerOpen by remember { mutableStateOf(false) }
    val grindState by grindLabVm.uiState.collectAsStateWithLifecycle()

    val user = currentUser

    // Only instantiate KnowledgeVaultViewModel and attach Firestore listeners while authenticated
    val vaultVm: KnowledgeVaultViewModel? = if (user != null) {
        key(user.uid) {
            viewModel(
                key = "vault_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        KnowledgeVaultViewModel(KnowledgeVaultRepository(context.applicationContext))
                    }
                }
            )
        }
    } else null

    // Auto-save any draft that triggered sign-in from a lab or Codex screen
    LaunchedEffect(user?.uid, vaultVm, pendingDraft) {
        val draft = pendingDraft
        if (user != null && vaultVm != null && draft != null) {
            pendingDraft = null
            vaultVm.saveDraft(draft) {
                activeTab = ForgeTab.VAULT
                scope.launch {
                    snackbarHostState.showSnackbar("Saved \"${draft.title.take(28)}\" to Knowledge Vault")
                }
            }
        }
    }

    val logToVault: (VaultDraft) -> Unit = { draft ->
        if (user != null && vaultVm != null) {
            vaultVm.saveDraft(draft) {
                scope.launch {
                    snackbarHostState.showSnackbar("Saved \"${draft.title.take(28)}\" to Vault")
                }
            }
        } else {
            pendingDraft = draft
            activeTab = ForgeTab.VAULT
            scope.launch {
                snackbarHostState.showSnackbar("Sign in with Google to save to your Vault")
            }
        }
    }

    val amber = MaterialTheme.colorScheme.primary
    val navContainer = MaterialTheme.colorScheme.surface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    if (inArena) {
        ArenaScreen(
            playerLevel = grindState.playerLevel,
            magicFindPercent = grindState.magicFindPercent,
            onExit = { inArena = false },
            onLogRunToVault = { draft ->
                inArena = false
                logToVault(draft)
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = navContainer,
                        tonalElevation = 4.dp
                    ) {
                        ForgeTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = amber,
                                    selectedTextColor = amber,
                                    indicatorColor = amber.copy(alpha = 0.16f),
                                    unselectedIconColor = muted,
                                    unselectedTextColor = muted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = navContainer
                    ) {
                        ForgeTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = amber,
                                    selectedTextColor = amber,
                                    indicatorColor = amber.copy(alpha = 0.16f),
                                    unselectedIconColor = muted,
                                    unselectedTextColor = muted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                val screenPadding = if (useRail) {
                    PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding()
                    )
                } else innerPadding

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        ForgeTab.CODEX -> CodexScreen(
                            contentPadding = screenPadding,
                            onLogToVault = logToVault,
                            onPlayArena = { inArena = true }
                        )
                        ForgeTab.SYSTEMS -> SystemsScreen(
                            contentPadding = screenPadding,
                            onLogToVault = logToVault
                        )
                        ForgeTab.GRIND -> GrindLabScreen(
                            viewModel = grindLabVm,
                            contentPadding = screenPadding,
                            onLogToVault = logToVault,
                            onPlayArena = { inArena = true }
                        )
                        ForgeTab.ANALYST -> AnalystScreen(
                            viewModel = analystVm,
                            onLogToVault = logToVault,
                            contentPadding = screenPadding
                        )
                        ForgeTab.VAULT -> {
                            if (user == null || vaultVm == null) {
                                AuthScreen(
                                    hasPendingDraft = pendingDraft != null,
                                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                                )
                            } else {
                                VaultScreen(
                                    viewModel = vaultVm,
                                    userEmail = user.email,
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    contentPadding = screenPadding
                                )
                            }
                        }
                    }

                    // Persistent Play Arena & Quick-Log triggers on Codex, Systems, Grind Lab, and Analyst
                    if (activeTab != ForgeTab.VAULT) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 16.dp,
                                    bottom = screenPadding.calculateBottomPadding() + 16.dp
                                )
                        ) {
                            if (activeTab != ForgeTab.CODEX && activeTab != ForgeTab.GRIND) {
                                ExtendedFloatingActionButton(
                                    onClick = { inArena = true },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                    text = { Text("Play", style = MaterialTheme.typography.labelLarge) },
                                    modifier = Modifier.testTag("global_play_arena_fab")
                                )
                            }
                            FloatingActionButton(
                                onClick = { quickComposerOpen = true },
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.testTag("quick_composer_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = "Quick-log prompt or note"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (quickComposerOpen) {
        QuickLogComposerSheet(
            contextLabel = activeTab.label,
            defaultPhase = activeTab.defaultPhase,
            defaultCategory = activeTab.defaultCategory,
            onDismiss = { quickComposerOpen = false },
            onSaveToVault = logToVault,
            onAskAnalyst = { prompt ->
                activeTab = ForgeTab.ANALYST
                analystVm.applyQuickPrompt(prompt)
            }
        )
    }
    }
}
