package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.PreferencesManager
import com.example.data.local.StudySprintDatabase
import com.example.data.remote.OpenRouterClient
import com.example.data.remote.OpenRouterService
import com.example.data.remote.YouTubeClient
import com.example.data.repository.StudyRepository
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.OnboardingScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.PrismBackground
import com.example.ui.screens.AiStudioHubScreen
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.AppDestination
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryHubScreen
import com.example.ui.screens.LibraryTab
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.PracticeTab
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.StudySprintTheme
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PracticeViewModel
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
        enableEdgeToEdge()
        setContent {
            StudySprintApp()
        }
    }
}

private enum class TopHub(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    PRACTICE("Practice", Icons.Rounded.Quiz),
    AI_STUDIO("AI Studio", Icons.Rounded.AutoAwesome),
    LIBRARY("Library", Icons.Rounded.MenuBook),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

private fun authUserFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    trySend(auth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

@Composable
private fun StudySprintApp() {
    val context = LocalContext.current.applicationContext
    val preferencesManager = remember(context) { PreferencesManager(context) }
    val settings by preferencesManager.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsSnapshot())
    val currentUser by remember { authUserFlow() }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    StudySprintTheme(themeMode = settings.themeMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { /* authUserFlow updates reactively */ })
        } else {
            key(user.uid) {
                AuthenticatedAppShell(
                    user = user,
                    preferencesManager = preferencesManager,
                    settings = settings,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    user: FirebaseUser,
    preferencesManager: PreferencesManager,
    settings: AppSettingsSnapshot,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(appContext) { StudySprintDatabase.getInstance(appContext) }
    val cloud = remember(appContext) { FirestoreSyncRepository(appContext) }
    val repository = remember(db, cloud) { StudyRepository(db, cloud) }
    val openRouterClient = remember(preferencesManager) { OpenRouterClient(preferencesManager) }
    val openRouterService = remember(openRouterClient, preferencesManager) {
        OpenRouterService(openRouterClient, preferencesManager)
    }
    val youTubeClient = remember(preferencesManager) { YouTubeClient(preferencesManager) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_${user.uid}",
        factory = viewModelFactory {
            initializer { MainViewModel(repository, preferencesManager, user) }
        },
    )
    val practiceViewModel: PracticeViewModel = viewModel(
        key = "practice_${user.uid}",
        factory = viewModelFactory {
            initializer { PracticeViewModel(repository, openRouterService, user.uid) }
        },
    )
    val aiStudioViewModel: AiStudioViewModel = viewModel(
        key = "ai_${user.uid}",
        factory = viewModelFactory {
            initializer { AiStudioViewModel(repository, openRouterService, user.uid) }
        },
    )
    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_${user.uid}",
        factory = viewModelFactory {
            initializer { LibraryViewModel(repository, openRouterService, youTubeClient, user.uid) }
        },
    )

    val dashboardState by mainViewModel.dashboardState.collectAsStateWithLifecycle()
    val focusState by practiceViewModel.focusState.collectAsStateWithLifecycle()
    val profile = dashboardState.profile

    if (profile == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (!profile.onboarded) {
        OnboardingScreen(
            profile = profile,
            onCompleteSetup = { name, board, level, stream, subjects, dailyGoal ->
                mainViewModel.updateAcademicProfile(
                    displayName = name,
                    board = board,
                    level = level,
                    stream = stream,
                    subjects = subjects,
                    dailyGoalMinutes = dailyGoal,
                )
            },
        )
        return
    }

    var activeHub by rememberSaveable { mutableStateOf(TopHub.HOME) }
    var practiceTab by rememberSaveable { mutableStateOf(PracticeTab.QUIZ) }
    var aiStudioTab by rememberSaveable { mutableStateOf(AiStudioTab.TUTOR) }
    var libraryTab by rememberSaveable { mutableStateOf(LibraryTab.NOTES) }

    val hideChromeForFocus = activeHub == TopHub.PRACTICE &&
        practiceTab == PracticeTab.FOCUS &&
        focusState.distractionFree &&
        focusState.running

    if (activeHub != TopHub.HOME && !hideChromeForFocus) {
        BackHandler {
            activeHub = TopHub.HOME
        }
    }

    fun navigate(dest: AppDestination) {
        when (dest) {
            AppDestination.HOME -> activeHub = TopHub.HOME
            AppDestination.RANDOM_QUIZ -> {
                practiceTab = PracticeTab.QUIZ
                activeHub = TopHub.PRACTICE
            }
            AppDestination.GAMIFY -> {
                practiceTab = PracticeTab.GAMIFY
                activeHub = TopHub.PRACTICE
            }
            AppDestination.FOCUS -> {
                practiceTab = PracticeTab.FOCUS
                activeHub = TopHub.PRACTICE
            }
            AppDestination.AI_TUTOR -> {
                aiStudioTab = AiStudioTab.TUTOR
                activeHub = TopHub.AI_STUDIO
            }
            AppDestination.VOICE_LEARNING -> {
                aiStudioTab = AiStudioTab.VOICE
                activeHub = TopHub.AI_STUDIO
            }
            AppDestination.ANIMATED_LEARNING -> {
                aiStudioTab = AiStudioTab.ANIMATED
                activeHub = TopHub.AI_STUDIO
            }
            AppDestination.LOCK_IN -> {
                aiStudioTab = AiStudioTab.LOCK_IN
                activeHub = TopHub.AI_STUDIO
            }
            AppDestination.NOTES -> {
                libraryTab = LibraryTab.NOTES
                activeHub = TopHub.LIBRARY
            }
            AppDestination.TEXTBOOK_SOLUTIONS -> {
                libraryTab = LibraryTab.TEXTBOOKS
                activeHub = TopHub.LIBRARY
            }
            AppDestination.YOUTUBE_LEARNING -> {
                libraryTab = LibraryTab.YOUTUBE
                activeHub = TopHub.LIBRARY
            }
            AppDestination.SETTINGS -> activeHub = TopHub.SETTINGS
        }
    }

    val studyColors = LocalStudyColors.current

    fun hubColor(hub: TopHub) = when (hub) {
        TopHub.HOME -> studyColors.violet
        TopHub.PRACTICE -> studyColors.sky
        TopHub.AI_STUDIO -> studyColors.pink
        TopHub.LIBRARY -> studyColors.mastery
        TopHub.SETTINGS -> studyColors.orange
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !hideChromeForFocus) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(color = studyColors.hairlineBorder)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            TopHub.entries.forEach { hub ->
                                val accent = hubColor(hub)
                                NavigationBarItem(
                                    selected = activeHub == hub,
                                    onClick = { activeHub = hub },
                                    icon = { Icon(hub.icon, contentDescription = hub.label) },
                                    label = { Text(hub.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = accent,
                                        selectedTextColor = accent,
                                        indicatorColor = accent.copy(alpha = 0.14f),
                                        unselectedIconColor = studyColors.subtleText,
                                        unselectedTextColor = studyColors.subtleText,
                                    ),
                                    modifier = Modifier.testTag("nav_${hub.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            PrismBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (useRail && !hideChromeForFocus) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.weight(0.1f))
                            TopHub.entries.forEach { hub ->
                                val accent = hubColor(hub)
                                NavigationRailItem(
                                    selected = activeHub == hub,
                                    onClick = { activeHub = hub },
                                    icon = { Icon(hub.icon, contentDescription = hub.label) },
                                    label = { Text(hub.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = accent,
                                        selectedTextColor = accent,
                                        indicatorColor = accent.copy(alpha = 0.18f),
                                    ),
                                    modifier = Modifier.testTag("rail_${hub.name.lowercase()}"),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize(),
                    ) {
                        when (activeHub) {
                            TopHub.HOME -> DashboardScreen(
                                state = dashboardState,
                                onNavigate = ::navigate,
                                onPracticeWeakTopic = { subject, chapter ->
                                    practiceViewModel.configureQuiz(
                                        board = EducationBoard.fromString(profile.board),
                                        level = AcademicLevel.fromString(profile.academicLevel),
                                        subject = subject,
                                        chapter = chapter,
                                    )
                                    practiceTab = PracticeTab.QUIZ
                                    activeHub = TopHub.PRACTICE
                                },
                            )
                            TopHub.PRACTICE -> PracticeHubScreen(
                                activeTab = practiceTab,
                                onSelectTab = { practiceTab = it },
                                profile = profile,
                                overview = dashboardState,
                                practiceViewModel = practiceViewModel,
                            )
                            TopHub.AI_STUDIO -> AiStudioHubScreen(
                                activeTab = aiStudioTab,
                                onSelectTab = { aiStudioTab = it },
                                profile = profile,
                                settings = settings,
                                viewModel = aiStudioViewModel,
                            )
                            TopHub.LIBRARY -> LibraryHubScreen(
                                activeTab = libraryTab,
                                onSelectTab = { libraryTab = it },
                                profile = profile,
                                viewModel = libraryViewModel,
                            )
                            TopHub.SETTINGS -> SettingsScreen(
                                profile = profile,
                                settings = settings,
                                mainViewModel = mainViewModel,
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
