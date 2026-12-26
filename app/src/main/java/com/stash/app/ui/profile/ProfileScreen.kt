package com.stash.app.ui.profile

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.R
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.dao.CompletedTaskStamp
import com.stash.app.data.prefs.AppLanguage
import com.stash.app.data.prefs.AppThemeMode
import com.stash.app.data.prefs.UserProfile
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.CategoryColorDot
import com.stash.app.ui.components.CategoryEditorDialog
import com.stash.app.ui.components.DayDetailSheet
import com.stash.app.ui.components.ErrorBanner
import com.stash.app.ui.components.GlassCard
import com.stash.app.ui.components.decodeSampledBitmap
import com.stash.app.ui.components.heatmapColorForCount
import com.stash.app.ui.theme.LocalStashPalette
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class ProfileUiState(
    val profile: UserProfile = UserProfile(),
    val today: LocalDate = LocalDate.now(),
    val dailyCounts: Map<LocalDate, Int> = emptyMap(),
    val overdueCompletionDays: Set<LocalDate> = emptySet(),
    val streakDays: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val selectedDate: LocalDate? = null,
    val selectedDayItems: List<NoteWithDetails> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val repository: StashRepository
) : ViewModel() {

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val actionErrorFlow = MutableStateFlow<String?>(null)

    private val recordsFlow = todayFlow.flatMapLatest { today ->
        val sinceMs = today
            .minusWeeks(52)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        repository.observeCompletedRecords(sinceMs)
    }

    private val selectedDayItemsFlow = selectedDateFlow.flatMapLatest { date ->
        if (date == null) flowOf(emptyList()) else repository.observeItemsForDay(date)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.profileFlow,
        todayFlow,
        recordsFlow,
        repository.observeCategories(),
        selectedDateFlow,
        selectedDayItemsFlow,
        actionErrorFlow
    ) { values ->
        val profile = values[0] as UserProfile
        val today = values[1] as LocalDate
        @Suppress("UNCHECKED_CAST")
        val records = values[2] as List<CompletedTaskStamp>
        @Suppress("UNCHECKED_CAST")
        val categories = values[3] as List<CategoryEntity>
        val selectedDate = values[4] as LocalDate?
        @Suppress("UNCHECKED_CAST")
        val selectedDayItems = values[5] as List<NoteWithDetails>
        val actionError = values[6] as String?

        val dailyCounts = StashRepository.bucketCompletionsByDay(records.map { it.completedAt })
        val overdueDays = StashRepository.overdueCompletionDays(records)
        val streakDays = StashRepository.calculateStreakDays(dailyCounts, today)

        ProfileUiState(
            profile = profile,
            today = today,
            dailyCounts = dailyCounts,
            overdueCompletionDays = overdueDays,
            streakDays = streakDays,
            categories = categories,
            selectedDate = selectedDate,
            selectedDayItems = selectedDayItems,
            isLoading = false,
            errorMessage = actionError
        )
    }.catch { throwable ->
        emit(
            ProfileUiState(
                isLoading = false,
                errorMessage = throwable.message ?: repository.currentStrings().errLoadProfile
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProfileUiState()
    )

    fun updateName(name: String) {
        viewModelScope.launch {
            runCatching { repository.updateProfileName(name) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSaveName }
        }
    }

    fun updateAvatar(uri: Uri) {
        viewModelScope.launch {
            val saved = runCatching { repository.updateProfileAvatarFromUri(uri) }.getOrNull()
            if (saved == null) {
                actionErrorFlow.value = repository.currentStrings().errSaveAvatar
            }
        }
    }

    fun updateNotificationSettings(enabled: Boolean, hour: Int) {
        viewModelScope.launch {
            runCatching { repository.updateNotificationSettings(enabled, hour) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSaveNotifications }
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            runCatching { repository.updateThemeMode(mode) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSavePreferences }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            runCatching { repository.updateLanguage(language) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSavePreferences }
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.addCategory(name, colorHex) }
                .onSuccess { id ->
                    if (id <= 0L) actionErrorFlow.value = repository.currentStrings().categoryDuplicateErr
                }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errAddCategory }
        }
    }

    fun updateCategory(category: CategoryEntity) {
        if (category.name.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.updateCategory(category) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errUpdateCategory }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteCategory(category) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errDeleteCategory }
        }
    }

    fun refreshTimeWindow() {
        val current = LocalDate.now()
        if (todayFlow.value != current) {
            todayFlow.value = current
        }
    }

    fun selectHeatmapDate(date: LocalDate?) {
        selectedDateFlow.value = date
    }

    fun clearError() {
        actionErrorFlow.value = null
    }

    companion object {
        fun factory(repository: StashRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProfileViewModel(repository) as T
                }
            }
    }
}

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onUpdateName: (String) -> Unit,
    onUpdateAvatar: (Uri) -> Unit,
    onUpdateNotifications: (Boolean, Int) -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSelectHeatmapDate: (LocalDate?) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = StashCopy
    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdateAvatar(uri)
    }

    val avatarBitmap by produceState<Bitmap?>(initialValue = null, key1 = uiState.profile.avatarPath) {
        val path = uiState.profile.avatarPath
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) { decodeSampledBitmap(File(path), reqSizePx = 256) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.profileTitle,
            style = StashTextStyles.ScreenTitle,
            color = StashColors.TextPrimary
        )

        if (uiState.errorMessage != null) {
            ErrorBanner(
                message = uiState.errorMessage,
                onDismiss = onClearError
            )
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = StashColors.AccentPrimary,
                    strokeWidth = 2.dp
                )
            }
        } else {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(StashColors.AccentSoftBg, CircleShape)
                            .border(BorderStroke(1.5.dp, StashColors.BorderGlass), CircleShape)
                            .clickable(role = Role.Button) {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .semantics { contentDescription = strings.changeAvatarA11y },
                        contentAlignment = Alignment.Center
                    ) {
                        val loaded = avatarBitmap
                        if (loaded != null) {
                            Image(
                                bitmap = loaded.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = uiState.profile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                                style = StashTextStyles.ScreenTitle,
                                color = StashColors.AccentPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.profile.name,
                            style = StashTextStyles.ScreenTitle,
                            color = StashColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { showEditNameDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(strings.editNameCta, color = StashColors.AccentPrimary)
                            }
                            TextButton(
                                onClick = {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(strings.changePhotoCta, color = StashColors.TextSecondaryOnAmbient)
                            }
                        }
                    }
                }
            }

            YearlyHeatmapCard(
                today = uiState.today,
                dailyCounts = uiState.dailyCounts,
                overdueDays = uiState.overdueCompletionDays,
                streakDays = uiState.streakDays,
                onDayClick = { onSelectHeatmapDate(it) }
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StashRadii.TaskCard),
                color = StashColors.SurfaceSolid,
                border = BorderStroke(1.dp, StashColors.BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsSectionHeader(
                        iconRes = R.drawable.ic_palette_rounded,
                        title = strings.appearanceSectionTitle
                    )

                    Text(
                        text = strings.themeLabel,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeOptions = listOf(
                            AppThemeMode.LIGHT to strings.themeLight,
                            AppThemeMode.DARK to strings.themeDark,
                            AppThemeMode.SYSTEM to strings.themeSystem
                        )
                        themeOptions.forEach { (modeOption, label) ->
                            SettingsChoiceChip(
                                label = label,
                                selected = uiState.profile.themeMode == modeOption,
                                onClick = { onUpdateThemeMode(modeOption) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = StashColors.BorderSubtle)

                    Text(
                        text = strings.languageLabel,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val languageOptions = listOf(
                            AppLanguage.EN to strings.languageEn,
                            AppLanguage.ID to strings.languageId
                        )
                        languageOptions.forEach { (langOption, label) ->
                            SettingsChoiceChip(
                                label = label,
                                selected = uiState.profile.language == langOption,
                                onClick = { onUpdateLanguage(langOption) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StashRadii.TaskCard),
                color = StashColors.SurfaceSolid,
                border = BorderStroke(1.dp, StashColors.BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingsSectionHeader(
                        iconRes = R.drawable.ic_bell_rounded,
                        title = strings.notificationsTitle
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.overdueReminderTitle,
                                style = StashTextStyles.BodyText,
                                color = StashColors.TextPrimary
                            )
                            Text(
                                text = strings.overdueReminderSubtitle,
                                style = StashTextStyles.LabelMuted,
                                color = StashColors.TextSecondaryOnAmbient
                            )
                        }
                        Switch(
                            checked = uiState.profile.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateNotifications(enabled, uiState.profile.notificationHour)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = StashColors.AccentSolid
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = StashColors.BorderSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.dailyCheckHourLabel,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HourStepperButton(
                                label = "-",
                                description = strings.decreaseHourA11y,
                                enabled = uiState.profile.notificationsEnabled,
                                onClick = {
                                    val next = (uiState.profile.notificationHour + 23) % 24
                                    onUpdateNotifications(uiState.profile.notificationsEnabled, next)
                                }
                            )
                            Text(
                                text = String.format(Locale.US, "%02d:00", uiState.profile.notificationHour),
                                style = StashTextStyles.MonoMeta,
                                color = StashColors.TextPrimary
                            )
                            HourStepperButton(
                                label = "+",
                                description = strings.increaseHourA11y,
                                enabled = uiState.profile.notificationsEnabled,
                                onClick = {
                                    val next = (uiState.profile.notificationHour + 1) % 24
                                    onUpdateNotifications(uiState.profile.notificationsEnabled, next)
                                }
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StashRadii.TaskCard),
                color = StashColors.SurfaceSolid,
                border = BorderStroke(1.dp, StashColors.BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsSectionHeader(
                            iconRes = R.drawable.ic_tag_rounded,
                            title = strings.categories
                        )
                        TextButton(onClick = { showAddCategoryDialog = true }) {
                            Text(strings.addShort, color = StashColors.AccentPrimary)
                        }
                    }

                    if (uiState.categories.isEmpty()) {
                        Text(
                            text = strings.categoriesEmpty,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    } else {
                        uiState.categories.forEachIndexed { index, category ->
                            if (index > 0) {
                                HorizontalDivider(color = StashColors.BorderSubtle)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryColorDot(color = Color(category.colorHex), sizeDp = 10.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.name,
                                        style = StashTextStyles.TaskTitle,
                                        color = StashColors.TextPrimary
                                    )
                                    Text(
                                        text = if (category.isDefault) strings.badgeDefault else strings.badgeCustom,
                                        style = StashTextStyles.MonoMeta,
                                        color = StashColors.TextSecondaryOnAmbient
                                    )
                                }
                                TextButton(onClick = { editingCategory = category }) {
                                    Text(strings.edit, color = StashColors.AccentPrimary)
                                }
                                IconButton(
                                    onClick = { pendingDeleteCategory = category },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_delete_rounded),
                                        contentDescription = strings.deleteCategoryA11y(category.name),
                                        tint = StashColors.TextSecondaryOnAmbient,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        EditNameDialog(
            initialName = uiState.profile.name,
            onDismiss = { showEditNameDialog = false },
            onConfirm = { newName ->
                onUpdateName(newName)
                showEditNameDialog = false
            }
        )
    }

    if (showAddCategoryDialog) {
        CategoryEditorDialog(
            dialogTitle = strings.addCategoryTitle,
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name, colorHex ->
                onAddCategory(name, colorHex)
                showAddCategoryDialog = false
            }
        )
    }

    editingCategory?.let { target ->
        CategoryEditorDialog(
            dialogTitle = strings.editCategoryTitle,
            initialName = target.name,
            initialColorHex = target.colorHex,
            onDismiss = { editingCategory = null },
            onConfirm = { name, colorHex ->
                onUpdateCategory(target.copy(name = name, colorHex = colorHex))
                editingCategory = null
            }
        )
    }

    pendingDeleteCategory?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = strings.deleteCategoryTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = strings.deleteCategoryBody(target.name),
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) {
                    Text(strings.cancel, color = StashColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(target)
                        pendingDeleteCategory = null
                    }
                ) {
                    Text(strings.delete, color = StashColors.StatusOverdueText)
                }
            }
        )
    }

    uiState.selectedDate?.let { selectedDate ->
        DayDetailSheet(
            date = selectedDate,
            items = uiState.selectedDayItems,
            onDismiss = { onSelectHeatmapDate(null) }
        )
    }
}

@Composable
private fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .background(
                if (selected) StashColors.AccentSoftBg else StashColors.SurfaceMuted,
                shape
            )
            .border(
                BorderStroke(
                    1.dp,
                    if (selected) StashColors.AccentPrimary else StashColors.BorderSubtle
                ),
                shape
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = StashTextStyles.LabelMuted,
            color = if (selected) StashColors.AccentPrimary else StashColors.TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun YearlyHeatmapCard(
    today: LocalDate,
    dailyCounts: Map<LocalDate, Int>,
    overdueDays: Set<LocalDate>,
    streakDays: Int,
    onDayClick: (LocalDate) -> Unit
) {
    val strings = StashCopy
    val palette = LocalStashPalette.current
    val startMonday = remember(today) {
        today.minusWeeks(52).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 52)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = StashRadii.ActivityStrip
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.yearActivityTitle,
                        style = StashTextStyles.TaskTitle,
                        color = StashColors.TextPrimary
                    )
                    Text(
                        text = strings.yearActivityHint,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(StashRadii.Chip))
                        .background(StashColors.AccentSoftBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_streak_rounded),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.streakSuffix(streakDays),
                        style = StashTextStyles.MonoMeta,
                        color = StashColors.AccentPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(count = 53, key = { it }) { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (dayOfWeek in 0..6) {
                            val date = startMonday.plusWeeks(week.toLong()).plusDays(dayOfWeek.toLong())
                            if (date.isAfter(today)) {
                                Spacer(modifier = Modifier.size(18.dp))
                            } else {
                                val count = dailyCounts[date] ?: 0
                                val hasOverdue = date in overdueDays
                                val cellShape = RoundedCornerShape(4.dp)
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(cellShape)
                                        .background(heatmapColorForCount(count, palette), cellShape)
                                        .clickable(role = Role.Button) { onDayClick(date) }
                                        .semantics {
                                            contentDescription = "$date: $count"
                                        }
                                ) {
                                    if (hasOverdue) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(StashColors.StatusOverdue, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(StashColors.StatusOverdue)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.overdueCompletedLegend,
                        style = StashTextStyles.MonoMeta,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StashColors.HeatmapLevels.forEach { levelColor ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(levelColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourStepperButton(
    label: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(shape)
            .background(StashColors.SurfaceMuted, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = StashTextStyles.TaskTitle,
            color = if (enabled) StashColors.TextPrimary else StashColors.TextSecondaryOnAmbient
        )
    }
}

@Composable
private fun EditNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = StashCopy
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = strings.editNameTitle,
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StashRadii.TaskCard),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StashColors.AccentPrimary,
                    unfocusedBorderColor = StashColors.BorderSubtle
                ),
                label = { Text(strings.nameLabel, style = StashTextStyles.LabelMuted) },
                placeholder = { Text(strings.nameHint, style = StashTextStyles.BodyText) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = StashColors.TextPrimary)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name.trim()) }
            ) {
                Text(
                    text = strings.save,
                    color = if (name.isNotBlank()) StashColors.AccentPrimary else StashColors.TextSecondaryOnAmbient
                )
            }
        }
    )
}

@Composable
private fun SettingsSectionHeader(
    @DrawableRes iconRes: Int,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(StashColors.AccentSoftBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = StashColors.AccentPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = StashTextStyles.TaskTitle,
            color = StashColors.TextPrimary
        )
    }
}
