package com.stash.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.AmbientMeshBackground
import com.stash.app.ui.components.FloatingBottomBar
import com.stash.app.ui.components.QuickCaptureSheet
import com.stash.app.ui.components.StashTab
import com.stash.app.ui.home.HomeScreen
import com.stash.app.ui.home.HomeViewModel
import com.stash.app.ui.notes.NotesScreen
import com.stash.app.ui.notes.NotesViewModel
import com.stash.app.ui.profile.ProfileScreen
import com.stash.app.ui.profile.ProfileViewModel
import com.stash.app.ui.tasks.TasksScreen
import com.stash.app.ui.tasks.TasksViewModel
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashTextStyles
import com.stash.app.ui.theme.StashTheme
import com.stash.app.worker.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as StashApp).container
        val repository = container.repository

        if (savedInstanceState == null) {
            handleIncomingIntent(intent, container)
        }

        val quickProfile = container.profilePreferences.readQuickSnapshot()

        setContent {
            val userProfile by repository.profileFlow
                .collectAsStateWithLifecycle(initialValue = quickProfile)

            StashTheme(
                themeMode = userProfile.themeMode,
                language = userProfile.language
            ) {
                var requestedNotificationPermission by rememberSaveable { mutableStateOf(false) }
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { }

                LaunchedEffect(Unit) {
                    if (!requestedNotificationPermission &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        requestedNotificationPermission = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                var selectedTab by rememberSaveable { mutableStateOf(StashTab.HOME) }
                var showQuickCapture by rememberSaveable { mutableStateOf(false) }
                var quickCaptureInitialIsTask by rememberSaveable { mutableStateOf(false) }
                var editingItem by remember { mutableStateOf<NoteWithDetails?>(null) }
                var showSplash by rememberSaveable { mutableStateOf(true) }
                val openNotesOnShare by container.openNotesOnShareSignal.collectAsStateWithLifecycle()
                val openTaskCapture by container.openTaskCaptureSignal.collectAsStateWithLifecycle()
                val pagerState = rememberPagerState(
                    initialPage = selectedTab.ordinal,
                    pageCount = { StashTab.entries.size }
                )

                LaunchedEffect(Unit) {
                    if (showSplash) {
                        delay(650L)
                        showSplash = false
                    }
                }

                LaunchedEffect(selectedTab) {
                    if (pagerState.currentPage != selectedTab.ordinal) {
                        pagerState.scrollToPage(selectedTab.ordinal)
                    }
                }

                LaunchedEffect(openNotesOnShare) {
                    if (openNotesOnShare) {
                        selectedTab = StashTab.NOTES
                        container.openNotesOnShareSignal.value = false
                    }
                }

                LaunchedEffect(openTaskCapture) {
                    if (openTaskCapture) {
                        quickCaptureInitialIsTask = true
                        showQuickCapture = true
                        container.openTaskCaptureSignal.value = false
                    }
                }

                fun openCapture(isTask: Boolean) {
                    editingItem = null
                    quickCaptureInitialIsTask = isTask
                    showQuickCapture = true
                }

                fun openEdit(item: NoteWithDetails) {
                    editingItem = item
                    quickCaptureInitialIsTask = item.note.type == ItemType.TASK
                    showQuickCapture = true
                }

                AmbientMeshBackground {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false,
                        beyondViewportPageCount = 3,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        when (StashTab.entries[page]) {
                            StashTab.HOME -> {
                                val homeViewModel: HomeViewModel = viewModel(
                                    factory = HomeViewModel.factory(repository)
                                )
                                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                                TabResumeRefreshEffect(homeViewModel::refreshTimeWindow)
                                HomeScreen(
                                    uiState = homeState,
                                    onToggleTask = homeViewModel::toggleTaskCompleted,
                                    onSnoozeTask = homeViewModel::snoozeTaskThreeDays,
                                    onSearchQueryChange = homeViewModel::updateSearchQuery,
                                    onNavigateTab = { nextTab -> selectedTab = nextTab },
                                    onSelectHeatmapDate = homeViewModel::selectHeatmapDate,
                                    onOpenQuickCapture = { openCapture(isTask = true) },
                                    onEditItem = ::openEdit,
                                    onClearError = homeViewModel::clearError
                                )
                            }

                            StashTab.TASKS -> {
                                val tasksViewModel: TasksViewModel = viewModel(
                                    factory = TasksViewModel.factory(repository)
                                )
                                val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
                                TabResumeRefreshEffect(tasksViewModel::refreshTimeWindow)
                                TasksScreen(
                                    uiState = tasksState,
                                    onSelectCategory = tasksViewModel::selectCategory,
                                    onToggleTask = tasksViewModel::toggleTaskCompleted,
                                    onSnoozeTask = tasksViewModel::snoozeTaskThreeDays,
                                    onDeleteTask = tasksViewModel::deleteTask,
                                    onClearCompleted = tasksViewModel::clearCompletedTasks,
                                    onToggleSubTask = tasksViewModel::toggleSubTaskCompleted,
                                    onAddSubTask = tasksViewModel::addSubTask,
                                    onDeleteSubTask = tasksViewModel::deleteSubTask,
                                    onAddCategory = tasksViewModel::addCategory,
                                    onOpenQuickCapture = { openCapture(isTask = true) },
                                    onEditTask = ::openEdit,
                                    onClearError = tasksViewModel::clearError
                                )
                            }

                            StashTab.NOTES -> {
                                val notesViewModel: NotesViewModel = viewModel(
                                    factory = NotesViewModel.factory(repository)
                                )
                                val notesState by notesViewModel.uiState.collectAsStateWithLifecycle()
                                NotesScreen(
                                    uiState = notesState,
                                    onFilterChange = notesViewModel::setFilter,
                                    onSearchQueryChange = notesViewModel::updateSearchQuery,
                                    onDeleteNote = notesViewModel::deleteNote,
                                    onOpenQuickCapture = { openCapture(isTask = false) },
                                    onEditNote = ::openEdit,
                                    onClearError = notesViewModel::clearError
                                )
                            }

                            StashTab.PROFILE -> {
                                val profileViewModel: ProfileViewModel = viewModel(
                                    factory = ProfileViewModel.factory(repository)
                                )
                                val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                                TabResumeRefreshEffect(profileViewModel::refreshTimeWindow)
                                ProfileScreen(
                                    uiState = profileState,
                                    onUpdateName = profileViewModel::updateName,
                                    onUpdateAvatar = profileViewModel::updateAvatar,
                                    onUpdateNotifications = profileViewModel::updateNotificationSettings,
                                    onUpdateThemeMode = profileViewModel::updateThemeMode,
                                    onUpdateLanguage = profileViewModel::updateLanguage,
                                    onAddCategory = profileViewModel::addCategory,
                                    onUpdateCategory = profileViewModel::updateCategory,
                                    onDeleteCategory = profileViewModel::deleteCategory,
                                    onSelectHeatmapDate = profileViewModel::selectHeatmapDate,
                                    onClearError = profileViewModel::clearError
                                )
                            }
                        }
                    }

                    FloatingBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        onQuickCaptureClick = { openCapture(isTask = selectedTab == StashTab.TASKS) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    if (showQuickCapture) {
                        val categories by repository.observeCategories()
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        QuickCaptureSheet(
                            categories = categories,
                            initialIsTask = quickCaptureInitialIsTask,
                            editingItem = editingItem,
                            createAudioFile = repository::createAudioOutputFile,
                            createCameraFile = repository::createCameraOutputFile,
                            onCreateCategory = { name, colorHex, onResult ->
                                container.appScope.launch {
                                    val result = runCatching {
                                        repository.addCategory(name, colorHex)
                                    }
                                    withContext(Dispatchers.Main) {
                                        onResult(result)
                                    }
                                }
                            },
                            onDismiss = {
                                editingItem = null
                                showQuickCapture = false
                            },
                            onSave = { type, title, content, mediaDrafts, categoryId, subTasks, dueAt, onResult ->
                                container.appScope.launch {
                                    val saved = runCatching {
                                        repository.saveNote(
                                            type = type,
                                            title = title,
                                            content = content,
                                            mediaDrafts = mediaDrafts,
                                            categoryId = categoryId,
                                            subTaskTitles = subTasks,
                                            dueAt = dueAt
                                        )
                                    }.isSuccess
                                    withContext(Dispatchers.Main) {
                                        onResult(saved)
                                        if (saved) {
                                            editingItem = null
                                            showQuickCapture = false
                                        }
                                    }
                                }
                            },
                            onUpdate = { targetItem, type, title, content, mediaDrafts, categoryId, subTaskDrafts, dueAt, onResult ->
                                container.appScope.launch {
                                    val saved = runCatching {
                                        repository.updateNote(
                                            existingItem = targetItem,
                                            type = type,
                                            title = title,
                                            content = content,
                                            mediaDrafts = mediaDrafts,
                                            categoryId = categoryId,
                                            subTaskDrafts = subTaskDrafts,
                                            dueAt = dueAt
                                        )
                                    }.isSuccess
                                    withContext(Dispatchers.Main) {
                                        onResult(saved)
                                        if (saved) {
                                            editingItem = null
                                            showQuickCapture = false
                                        }
                                    }
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(260))
                    ) {
                        StashSplashOverlay()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent, (application as StashApp).container)
    }

    private fun handleIncomingIntent(intent: Intent?, container: AppContainer) {
        when (intent?.action) {
            ACTION_OPEN_TASK_CAPTURE -> {
                intent.action = null
                container.openTaskCaptureSignal.value = true
                return
            }
            Intent.ACTION_SEND -> Unit
            else -> return
        }

        val mime = intent.type.orEmpty()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        // Clear action immediately so configuration changes do not re-import the same share.
        intent.action = null

        val itemType = when {
            streamUri == null -> ItemType.TEXT
            mime.startsWith("image/") -> ItemType.IMAGE
            mime.startsWith("video/") -> ItemType.VIDEO
            mime.startsWith("audio/") -> ItemType.AUDIO
            else -> ItemType.TEXT
        }

        if (itemType == ItemType.TEXT && subject.isBlank() && sharedText.isBlank()) return

        val appContext = applicationContext
        // Run copy/insert on appScope so activity recreation does not cancel large media imports.
        container.appScope.launch {
            runCatching {
                container.repository.saveNote(
                    type = itemType,
                    title = subject,
                    content = sharedText,
                    mediaUri = streamUri
                )
            }.onSuccess {
                container.openNotesOnShareSignal.value = true
                container.repository.refreshCachedLanguage()
                val msg = container.repository.currentStrings().shareSavedToast
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                container.repository.refreshCachedLanguage()
                val msg = container.repository.currentStrings().shareFailedToast
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        const val ACTION_OPEN_TASK_CAPTURE = "com.stash.app.action.OPEN_TASK_CAPTURE"
    }
}

@Composable
private fun StashSplashOverlay() {
    val logoScale = remember { Animatable(0.82f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        contentAlpha.animateTo(1f, animationSpec = tween(durationMillis = 280))
    }

    AmbientMeshBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_stash_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .scale(logoScale.value)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Stash",
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        }
    }
}

@Composable
private fun TabResumeRefreshEffect(onRefresh: () -> Unit) {
    LaunchedEffect(Unit) { onRefresh() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
