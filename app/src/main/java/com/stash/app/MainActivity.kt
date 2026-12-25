package com.stash.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stash.app.ui.components.AmbientMeshBackground
import com.stash.app.ui.components.FloatingBottomBar
import com.stash.app.ui.components.GlassCard
import com.stash.app.ui.components.QuickCaptureSheet
import com.stash.app.ui.components.StashTab
import com.stash.app.ui.home.HomeScreen
import com.stash.app.ui.home.HomeViewModel
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashTextStyles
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
                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            homeViewModel.refreshTimeWindow()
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
                            onOpenQuickCapture = { showQuickCapture = true },
                            onClearError = homeViewModel::clearError
                        )

                        else -> PhaseFourTabPlaceholder(
                            tab = selectedTab,
                            onBackHome = { selectedTab = StashTab.HOME }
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

// TODO(Fase 4): Replace with TasksScreen, NotesScreen, and ProfileScreen once built.
@Composable
private fun PhaseFourTabPlaceholder(
    tab: StashTab,
    onBackHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${tab.label} (Coming soon)",
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
                Text(
                    text = "Halaman ${tab.label} dijadwalkan di Fase 4. Gunakan tab Home atau tombol + untuk mencatat sementara.",
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onBackHome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StashColors.AccentPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Kembali ke Home",
                        style = StashTextStyles.LabelMuted
                    )
                }
            }
        }
    }
}
