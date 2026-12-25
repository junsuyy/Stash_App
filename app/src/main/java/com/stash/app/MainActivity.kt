package com.stash.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.stash.app.ui.theme.StashTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as StashApp).container.repository

        setContent {
            StashTheme {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(repository)
                )
                val tasksViewModel: TasksViewModel = viewModel(
                    factory = TasksViewModel.factory(repository)
                )
                val notesViewModel: NotesViewModel = viewModel(
                    factory = NotesViewModel.factory(repository)
                )
                val profileViewModel: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.factory(repository)
                )

                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
                val notesState by notesViewModel.uiState.collectAsStateWithLifecycle()
                val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            homeViewModel.refreshTimeWindow()
                            tasksViewModel.refreshTimeWindow()
                            profileViewModel.refreshTimeWindow()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                var selectedTab by rememberSaveable { mutableStateOf(StashTab.HOME) }
                var showQuickCapture by rememberSaveable { mutableStateOf(false) }

                AmbientMeshBackground {
                    when (selectedTab) {
                        StashTab.HOME -> HomeScreen(
                            uiState = homeState,
                            onToggleTask = homeViewModel::toggleTaskCompleted,
                            onSnoozeTask = homeViewModel::snoozeTaskThreeDays,
                            onSearchQueryChange = homeViewModel::updateSearchQuery,
                            onNavigateTab = { tab -> selectedTab = tab },
                            onSelectHeatmapDate = homeViewModel::selectHeatmapDate,
                            onOpenQuickCapture = { showQuickCapture = true },
                            onClearError = homeViewModel::clearError
                        )

                        StashTab.TASKS -> TasksScreen(
                            uiState = tasksState,
                            onSelectCategory = tasksViewModel::selectCategory,
                            onToggleTask = tasksViewModel::toggleTaskCompleted,
                            onSnoozeTask = tasksViewModel::snoozeTaskThreeDays,
                            onDeleteTask = tasksViewModel::deleteTask,
                            onToggleSubTask = tasksViewModel::toggleSubTaskCompleted,
                            onAddSubTask = tasksViewModel::addSubTask,
                            onDeleteSubTask = tasksViewModel::deleteSubTask,
                            onAddCategory = tasksViewModel::addCategory,
                            onOpenQuickCapture = { showQuickCapture = true },
                            onClearError = tasksViewModel::clearError
                        )

                        StashTab.NOTES -> NotesScreen(
                            uiState = notesState,
                            onFilterChange = notesViewModel::setFilter,
                            onSearchQueryChange = notesViewModel::updateSearchQuery,
                            onDeleteNote = notesViewModel::deleteNote,
                            onOpenQuickCapture = { showQuickCapture = true },
                            onClearError = notesViewModel::clearError
                        )

                        StashTab.PROFILE -> ProfileScreen(
                            uiState = profileState,
                            onUpdateName = profileViewModel::updateName,
                            onUpdateAvatar = profileViewModel::updateAvatar,
                            onUpdateNotifications = profileViewModel::updateNotificationSettings,
                            onAddCategory = profileViewModel::addCategory,
                            onUpdateCategory = profileViewModel::updateCategory,
                            onDeleteCategory = profileViewModel::deleteCategory,
                            onSelectHeatmapDate = profileViewModel::selectHeatmapDate,
                            onClearError = profileViewModel::clearError
                        )
                    }

                    FloatingBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        onQuickCaptureClick = { showQuickCapture = true },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    if (showQuickCapture) {
                        QuickCaptureSheet(
                            categories = homeState.categories,
                            createAudioFile = homeViewModel::createAudioOutputFile,
                            onDismiss = { showQuickCapture = false },
                            onSave = { type, title, content, mediaUri, audioPath, categoryId, subTasks, onResult ->
                                homeViewModel.saveQuickCapture(
                                    type = type,
                                    title = title,
                                    content = content,
                                    mediaUri = mediaUri,
                                    internalAudioPath = audioPath,
                                    categoryId = categoryId,
                                    subTaskTitles = subTasks,
                                    onResult = { success ->
                                        onResult(success)
                                        if (success) showQuickCapture = false
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
