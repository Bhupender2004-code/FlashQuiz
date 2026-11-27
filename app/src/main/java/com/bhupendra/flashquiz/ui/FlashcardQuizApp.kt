package com.bhupendra.flashquiz.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.ui.components.ConfirmDeleteDialog
import com.bhupendra.flashquiz.ui.components.ConfirmResetDialog
import com.bhupendra.flashquiz.ui.screens.DashboardScreen
import com.bhupendra.flashquiz.ui.screens.FlashcardEditorSheet
import com.bhupendra.flashquiz.ui.screens.LearnScreen
import com.bhupendra.flashquiz.ui.screens.ManageScreen
import com.bhupendra.flashquiz.ui.screens.ProgressScreen
import com.bhupendra.flashquiz.ui.screens.SettingsScreen
import com.bhupendra.flashquiz.ui.theme.FlashcardTheme
import kotlinx.coroutines.flow.merge

@Composable
fun FlashcardQuizApp(
    viewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    ),
    settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var lastSnackbarIsError by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel, settingsViewModel) {
        merge(viewModel.snackbarEvents, settingsViewModel.snackbarEvents).collect { event ->
            lastSnackbarIsError = event.isError
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = context.getString(event.messageResId),
                duration = SnackbarDuration.Short
            )
        }
    }

    if (uiState.currentTab != AppTab.DASHBOARD && uiState.editorState == null) {
        BackHandler {
            viewModel.selectTab(AppTab.DASHBOARD)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (lastSnackbarIsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            FlashcardTheme.colors.success
                        },
                        contentColor = if (lastSnackbarIsError) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            FlashcardTheme.colors.onSuccess
                        }
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.testTag("bottom_navigation_bar")
                    ) {
                        NavItems.forEach { item ->
                            val selected = uiState.currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelResId)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelResId),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (uiState.currentTab == AppTab.DASHBOARD || uiState.currentTab == AppTab.MANAGE) {
                    FloatingActionButton(
                        onClick = viewModel::openAddEditor,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("fab_add_flashcard")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_new_flashcard)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("side_navigation_rail")
                    ) {
                        NavItems.forEach { item ->
                            val selected = uiState.currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelResId)
                                    )
                                },
                                label = { Text(stringResource(item.labelResId)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    when (uiState.currentTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onStartLearning = { viewModel.startLearning() },
                            onAddNewFlashcard = viewModel::openAddEditor,
                            onViewAllClick = { viewModel.selectTab(AppTab.MANAGE) },
                            onStudyCard = { id -> viewModel.startLearning(id) },
                            onEditCard = viewModel::openEditEditor,
                            onDeleteCard = viewModel::requestDeleteCard,
                            onRestoreSamples = viewModel::requestResetSamples,
                            onRetryLoad = viewModel::retryLoad
                        )

                        AppTab.LEARN -> LearnScreen(
                            uiState = uiState,
                            onSelectStudyCategory = viewModel::setStudyCategory,
                            onToggleFlip = viewModel::toggleCardFlip,
                            onToggleCompleted = viewModel::toggleCurrentCardCompleted,
                            onPrevious = viewModel::previousStudyCard,
                            onNext = viewModel::nextStudyCard,
                            onRestartSession = viewModel::restartStudySession,
                            onBackToDashboard = { viewModel.selectTab(AppTab.DASHBOARD) },
                            onAddNewFlashcard = viewModel::openAddEditor,
                            onRetryLoad = viewModel::retryLoad
                        )

                        AppTab.PROGRESS -> ProgressScreen(
                            uiState = uiState,
                            onPracticeCategory = viewModel::startLearningCategory,
                            onStudyCard = { id -> viewModel.startLearning(id) },
                            onToggleCardCompleted = viewModel::toggleCardCompleted,
                            onStartLearning = { viewModel.startLearning() },
                            onAddNewFlashcard = viewModel::openAddEditor,
                            onRestoreSamples = viewModel::requestResetSamples,
                            onRetryLoad = viewModel::retryLoad
                        )

                        AppTab.MANAGE -> ManageScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onCategorySelect = viewModel::setManageCategory,
                            onClearFilters = viewModel::clearManageFilters,
                            onAddNewFlashcard = viewModel::openAddEditor,
                            onStudyCard = { id -> viewModel.startLearning(id) },
                            onEditCard = viewModel::openEditEditor,
                            onDeleteCard = viewModel::requestDeleteCard,
                            onResetSamplesClick = viewModel::requestResetSamples,
                            onRetryLoad = viewModel::retryLoad
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            themeMode = themeMode,
                            onSelectThemeMode = settingsViewModel::selectThemeMode,
                            onBrowserLaunchFailed = settingsViewModel::onBrowserLaunchFailed
                        )
                    }
                }
            }
        }

        uiState.editorState?.let { editor ->
            FlashcardEditorSheet(
                editorState = editor,
                existingCategories = uiState.categories,
                useDialogLayout = isWideScreen,
                onQuestionChange = viewModel::updateEditorQuestion,
                onAnswerChange = viewModel::updateEditorAnswer,
                onCategoryChange = viewModel::updateEditorCategory,
                onSave = viewModel::saveEditorCard,
                onDismiss = viewModel::closeEditor
            )
        }
    }

    uiState.pendingDeleteCard?.let { card ->
        ConfirmDeleteDialog(
            card = card,
            onConfirm = viewModel::confirmDeleteCard,
            onDismiss = viewModel::dismissDeleteDialog
        )
    }

    if (uiState.showResetDialog) {
        ConfirmResetDialog(
            onConfirm = viewModel::confirmResetSamples,
            onDismiss = viewModel::dismissResetDialog
        )
    }
}

private data class NavItem(
    val tab: AppTab,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NavItems = listOf(
    NavItem(
        tab = AppTab.DASHBOARD,
        labelResId = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    NavItem(
        tab = AppTab.LEARN,
        labelResId = R.string.nav_learn,
        selectedIcon = Icons.Filled.School,
        unselectedIcon = Icons.Outlined.School,
        testTag = "nav_learn"
    ),
    NavItem(
        tab = AppTab.PROGRESS,
        labelResId = R.string.nav_progress,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_progress"
    ),
    NavItem(
        tab = AppTab.MANAGE,
        labelResId = R.string.nav_manage,
        selectedIcon = Icons.Filled.FolderCopy,
        unselectedIcon = Icons.Outlined.FolderCopy,
        testTag = "nav_manage"
    ),
    NavItem(
        tab = AppTab.SETTINGS,
        labelResId = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)
