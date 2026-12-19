package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.signOutUser
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun StudioHomeScreen(
    viewModel: StudioViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val brandKit by viewModel.brandKit.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()

    val ideaTopic by viewModel.ideaTopic.collectAsStateWithLifecycle()
    val ideaInputError by viewModel.ideaInputError.collectAsStateWithLifecycle()
    val ideaAngle by viewModel.ideaAngle.collectAsStateWithLifecycle()
    val ideaState by viewModel.ideaState.collectAsStateWithLifecycle()

    val scriptTopic by viewModel.scriptTopic.collectAsStateWithLifecycle()
    val scriptInputError by viewModel.scriptInputError.collectAsStateWithLifecycle()
    val selectedFramework by viewModel.selectedFramework.collectAsStateWithLifecycle()
    val slideCount by viewModel.slideCount.collectAsStateWithLifecycle()
    val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
    val scriptState by viewModel.scriptState.collectAsStateWithLifecycle()

    val visualConcept by viewModel.visualConcept.collectAsStateWithLifecycle()
    val visualStyle by viewModel.visualStyle.collectAsStateWithLifecycle()
    val visualRatio by viewModel.visualRatio.collectAsStateWithLifecycle()
    val visualLighting by viewModel.visualLighting.collectAsStateWithLifecycle()
    val visualState by viewModel.visualState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val navItems = remember {
        listOf(
            Triple(StudioTab.IDEA, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
            Triple(StudioTab.COPYWRITER, Icons.Filled.EditNote, Icons.Outlined.EditNote),
            Triple(StudioTab.VISUAL, Icons.Filled.Image, Icons.Outlined.Image),
            Triple(StudioTab.LIBRARY, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (selectedTab) {
                        StudioTab.IDEA -> IdeaGeneratorTab(
                            brandKit = brandKit,
                            topic = ideaTopic,
                            inputError = ideaInputError,
                            selectedAngle = ideaAngle,
                            ideaState = ideaState,
                            onTopicChange = viewModel::updateIdeaTopic,
                            onSelectAngle = viewModel::selectIdeaAngle,
                            onGenerate = viewModel::generateIdeas,
                            onSaveIdea = viewModel::saveIdeaDraft,
                            onUseIdeaInCopywriter = viewModel::sendIdeaToCopywriter,
                            onShowMessage = showMessage,
                            modifier = contentModifier
                        )

                        StudioTab.COPYWRITER -> CopywriterTab(
                            brandKit = brandKit,
                            topic = scriptTopic,
                            inputError = scriptInputError,
                            selectedFramework = selectedFramework,
                            slideCount = slideCount,
                            selectedTone = selectedTone,
                            scriptState = scriptState,
                            onTopicChange = viewModel::updateScriptTopic,
                            onSelectFramework = viewModel::selectFramework,
                            onSelectSlideCount = viewModel::selectSlideCount,
                            onSelectTone = viewModel::selectTone,
                            onGenerate = viewModel::generateScript,
                            onSaveScript = viewModel::saveScriptDraft,
                            onSendCueToVisual = viewModel::sendCueToVisualStudio,
                            onShowMessage = showMessage,
                            modifier = contentModifier
                        )

                        StudioTab.VISUAL -> VisualStudioTab(
                            concept = visualConcept,
                            selectedStyle = visualStyle,
                            selectedRatio = visualRatio,
                            selectedLighting = visualLighting,
                            visualState = visualState,
                            onConceptChange = viewModel::updateVisualConcept,
                            onSelectStyle = viewModel::selectVisualStyle,
                            onSelectRatio = viewModel::selectVisualRatio,
                            onSelectLighting = viewModel::selectVisualLighting,
                            onGenerate = viewModel::generateVisualPrompt,
                            onSavePrompt = viewModel::saveVisualDraft,
                            onShowMessage = showMessage,
                            modifier = contentModifier
                        )

                        StudioTab.LIBRARY -> LibraryTab(
                            brandKit = brandKit,
                            libraryState = libraryState,
                            onSaveBrandKit = viewModel::saveBrandKit,
                            onToggleFavorite = viewModel::toggleDraftFavorite,
                            onDeleteDraft = viewModel::deleteDraft,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            onShowMessage = showMessage,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
