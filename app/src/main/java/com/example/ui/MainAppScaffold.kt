package com.example.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.EconContentRepository
import com.example.data.FirestoreProgressRepository
import com.example.data.GeminiTutorRepository
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.ui.auth.signOutFromApp
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.TutorChatBottomSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EssaysScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.QuizScreen
import com.example.viewmodel.EconViewModel

const val ROUTE_HOME = "home"
const val ROUTE_MCQS = "mcqs"
const val ROUTE_FLASHCARDS = "flashcards"
const val ROUTE_ESSAYS = "essays"
const val ROUTE_LEADERBOARD = "leaderboard"

private data class EconNavDestination(
    val route: String,
    val labelOf: (UiStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val EconDestinations = listOf(
    EconNavDestination(
        route = ROUTE_HOME,
        labelOf = { it.navHome },
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    EconNavDestination(
        route = ROUTE_MCQS,
        labelOf = { it.navMcqs },
        selectedIcon = Icons.Filled.Quiz,
        unselectedIcon = Icons.Outlined.Quiz,
        testTag = "nav_tab_mcqs"
    ),
    EconNavDestination(
        route = ROUTE_FLASHCARDS,
        labelOf = { it.navFlashcards },
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style,
        testTag = "nav_tab_flashcards"
    ),
    EconNavDestination(
        route = ROUTE_ESSAYS,
        labelOf = { it.navEssays },
        selectedIcon = Icons.Filled.EditNote,
        unselectedIcon = Icons.Outlined.EditNote,
        testTag = "nav_tab_essays"
    ),
    EconNavDestination(
        route = ROUTE_LEADERBOARD,
        labelOf = { it.navRanks },
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_tab_ranks"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    currentUserId: String,
    displayName: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = AppStrings.get(currentLanguage)

    val viewModel: EconViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                EconViewModel(
                    contentRepo = EconContentRepository(app),
                    progressRepo = FirestoreProgressRepository(app),
                    aiRepo = GeminiTutorRepository(),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val allMcqs by viewModel.allMcqs.collectAsStateWithLifecycle()
    val customFlashcards by viewModel.customFlashcards.collectAsStateWithLifecycle()
    val userStatsState by viewModel.userStatsState.collectAsStateWithLifecycle()
    val mcqProgressState by viewModel.mcqProgressState.collectAsStateWithLifecycle()
    val flashcardProgressState by viewModel.flashcardProgressState.collectAsStateWithLifecycle()
    val essaySubmissionsState by viewModel.essaySubmissionsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val essayGradeState by viewModel.essayGradeState.collectAsStateWithLifecycle()
    val customCardsState by viewModel.customCardsState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingTutorReply by viewModel.streamingTutorReply.collectAsStateWithLifecycle()
    val tutorError by viewModel.tutorError.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    var quizPaperFilter by rememberSaveable { mutableIntStateOf(0) }
    var showTutorSheet by rememberSaveable { mutableStateOf(false) }
    var tutorPrefill by rememberSaveable { mutableStateOf<String?>(null) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionError) {
        val message = actionError
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearActionError()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTutor(prefill: String? = null) {
        tutorPrefill = prefill
        showTutorSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = Color.White,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.size(12.dp))
                    EconDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = dest.labelOf(strings)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(dest.route) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.White,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Column {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.topBarSubtitle(displayName),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                LanguageTogglePill(
                                    currentLanguage = currentLanguage,
                                    onSelectLanguage = onSelectLanguage,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                FilledTonalButton(
                                    onClick = { openTutor(null) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .padding(end = 2.dp)
                                        .testTag("open_tutor_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.aiTutorLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { showSignOutDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = strings.signOut,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = Color.White,
                                tonalElevation = 0.dp
                            ) {
                                EconDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = dest.labelOf(strings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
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
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            DashboardScreen(
                                displayName = displayName,
                                currentUserId = currentUserId,
                                statsState = userStatsState,
                                leaderboardState = leaderboardState,
                                totalFlashcardsCount = viewModel.curatedFlashcards.size + customFlashcards.size,
                                onOpenQuizPaper = { paper ->
                                    quizPaperFilter = paper
                                    navigateToTab(ROUTE_MCQS)
                                },
                                onOpenFlashcards = { navigateToTab(ROUTE_FLASHCARDS) },
                                onOpenEssays = { navigateToTab(ROUTE_ESSAYS) },
                                onOpenLeaderboard = { navigateToTab(ROUTE_LEADERBOARD) },
                                onOpenTutor = { openTutor(null) }
                            )
                        }

                        composable(ROUTE_MCQS) {
                            QuizScreen(
                                allMcqs = allMcqs,
                                mcqProgressState = mcqProgressState,
                                initialPaperFilter = quizPaperFilter,
                                onSelectAnswer = { question, optionIdx ->
                                    viewModel.submitMcqAnswer(question, optionIdx)
                                },
                                onAskTutorAboutMcq = { question ->
                                    val localizedOpts = question.localizedOptions(currentLanguage)
                                    val correctOpt = localizedOpts.getOrElse(question.correctIndex) { "" }
                                    openTutor(
                                        strings.explainMcqPrompt(
                                            question.paper,
                                            question.localizedChapter(currentLanguage),
                                            question.localizedQuestion(currentLanguage),
                                            correctOpt
                                        )
                                    )
                                }
                            )
                        }

                        composable(ROUTE_FLASHCARDS) {
                            FlashcardsScreen(
                                curatedCards = viewModel.curatedFlashcards,
                                customCards = customFlashcards,
                                progressState = flashcardProgressState,
                                customCardsState = customCardsState,
                                onMarkCard = { card, mastered ->
                                    viewModel.markFlashcard(card, mastered)
                                },
                                onGenerateAiCards = { paper, topic ->
                                    viewModel.generateCustomFlashcards(paper, topic, currentLanguage)
                                },
                                onClearAiCardsState = { viewModel.clearCustomCardsState() },
                                onAskTutorAboutCard = { card ->
                                    openTutor(
                                        strings.explainCardPrompt(
                                            card.paper,
                                            card.localizedTerm(currentLanguage),
                                            card.localizedChapter(currentLanguage),
                                            card.localizedDiagramCue(currentLanguage)
                                        )
                                    )
                                }
                            )
                        }

                        composable(ROUTE_ESSAYS) {
                            EssaysScreen(
                                prompts = viewModel.essayPrompts,
                                submissionsState = essaySubmissionsState,
                                essayGradeState = essayGradeState,
                                onSubmitEssay = { prompt, draft ->
                                    viewModel.submitPracticeEssay(prompt, draft, currentLanguage)
                                },
                                onClearGradeState = { viewModel.clearEssayGradeState() }
                            )
                        }

                        composable(ROUTE_LEADERBOARD) {
                            LeaderboardScreen(
                                currentUserId = currentUserId,
                                leaderboardState = leaderboardState
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTutorSheet) {
        TutorChatBottomSheet(
            messages = chatMessages,
            streamingReply = streamingTutorReply,
            errorMessage = tutorError,
            prefillQuestion = tutorPrefill,
            onSend = { question ->
                tutorPrefill = null
                viewModel.sendTutorQuestion(question, currentLanguage)
            },
            onDismiss = {
                showTutorSheet = false
                tutorPrefill = null
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = strings.signOutConfirmTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = strings.signOutConfirmBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        signOutFromApp(credentialManager = credentialManager, scope = scope)
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(strings.signOut)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
