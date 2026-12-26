package com.stash.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.stash.app.R
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.MediaDraft
import com.stash.app.data.repository.StashRepository
import com.stash.app.data.repository.SubTaskDraft
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashStrings
import com.stash.app.ui.theme.StashTextStyles
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class CaptureMode {
    NOTE,
    TASK;

    fun label(strings: StashStrings): String = when (this) {
        NOTE -> strings.captureModeNote
        TASK -> strings.captureModeTask
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
    categories: List<CategoryEntity>,
    initialIsTask: Boolean = false,
    editingItem: NoteWithDetails? = null,
    createAudioFile: () -> File,
    createCameraFile: (isVideo: Boolean) -> File = { isVideo ->
        val dir = File(System.getProperty("java.io.tmpdir"), "stash_media").apply { mkdirs() }
        File(dir, if (isVideo) "vid_${System.currentTimeMillis()}.mp4" else "cam_${System.currentTimeMillis()}.jpg")
    },
    onCreateCategory: (
        name: String,
        colorHex: Long,
        onResult: (Result<Long>) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        type: ItemType,
        title: String,
        content: String,
        mediaDrafts: List<MediaDraft>,
        categoryId: Long?,
        subTaskTitles: List<String>,
        dueAt: Long?,
        onResult: (Boolean) -> Unit
    ) -> Unit,
    onUpdate: (
        existingItem: NoteWithDetails,
        type: ItemType,
        title: String,
        content: String,
        mediaDrafts: List<MediaDraft>,
        categoryId: Long?,
        subTaskDrafts: List<SubTaskDraft>,
        dueAt: Long?,
        onResult: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, onResult -> onResult(false) }
) {
    val context = LocalContext.current
    val strings = StashCopy
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditMode = editingItem != null
    val existingPaths = remember(editingItem?.note?.id) {
        editingItem?.orderedMediaItems()?.mapTo(mutableSetOf()) { it.filePath }.orEmpty()
    }

    var mode by remember(initialIsTask, editingItem?.note?.id) {
        val initial = if (editingItem != null) {
            if (editingItem.note.type == ItemType.TASK) CaptureMode.TASK else CaptureMode.NOTE
        } else if (initialIsTask) {
            CaptureMode.TASK
        } else {
            CaptureMode.NOTE
        }
        mutableStateOf(initial)
    }
    var title by remember(editingItem?.note?.id) { mutableStateOf(editingItem?.note?.title.orEmpty()) }
    var content by remember(editingItem?.note?.id) { mutableStateOf(editingItem?.note?.content.orEmpty()) }
    var selectedCategoryId by remember(editingItem?.note?.id) {
        mutableStateOf(editingItem?.note?.categoryId)
    }
    var selectedDueAt by remember(editingItem?.note?.id) {
        mutableStateOf(editingItem?.note?.dueAt)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var subTaskDraft by remember { mutableStateOf("") }
    val subTasks = remember(editingItem?.note?.id) {
        mutableStateListOf<SubTaskDraft>().apply {
            editingItem?.subTasks
                ?.sortedBy { it.sortOrder }
                ?.forEach { add(SubTaskDraft(id = it.id, title = it.title, isCompleted = it.isCompleted)) }
        }
    }
    val mediaDrafts = remember(editingItem?.note?.id) {
        mutableStateListOf<MediaDraft>().apply {
            editingItem?.orderedMediaItems()?.forEachIndexed { idx, media ->
                val label = when (media.type) {
                    ItemType.VIDEO -> "${strings.videoAttached} ${idx + 1}"
                    ItemType.AUDIO -> "${strings.mediaVoice} ${idx + 1}"
                    else -> "${strings.photoAttached} ${idx + 1}"
                }
                add(MediaDraft(type = media.type, internalPath = media.filePath, label = label))
            }
        }
    }

    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var activeAudioFile by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var savedSuccessfully by remember { mutableStateOf(false) }
    var nextMediaIndex by remember(editingItem?.note?.id) {
        mutableIntStateOf((editingItem?.orderedMediaItems()?.size ?: 0) + 1)
    }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var isCreatingCategory by remember { mutableStateOf(false) }
    var categoryDialogError by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingMediaSourceType by remember { mutableStateOf<ItemType?>(null) }

    fun appendSubTask() {
        val trimmed = subTaskDraft.trim()
        if (trimmed.isNotEmpty()) {
            subTasks.add(SubTaskDraft(title = trimmed))
            subTaskDraft = ""
        }
    }

    fun appendPickedUris(uris: List<Uri>, type: ItemType) {
        val slotsLeft = (StashRepository.MAX_MEDIA_ATTACHMENTS - mediaDrafts.size).coerceAtLeast(0)
        if (slotsLeft == 0) {
            captureError = strings.mediaLimitErr
            return
        }
        val accepted = uris.take(slotsLeft)
        val baseLabel = when (type) {
            ItemType.VIDEO -> strings.videoAttached
            ItemType.AUDIO -> strings.mediaVoice
            else -> strings.photoAttached
        }
        accepted.forEach { uri ->
            mediaDrafts.add(MediaDraft(type = type, uri = uri, label = "$baseLabel ${nextMediaIndex++}"))
        }
        captureError = if (uris.size > slotsLeft) strings.mediaLimitErr else null
    }

    fun stopAndReleaseRecorder(keepFile: Boolean) {
        val active = recorder
        val stoppedOk = if (active != null) {
            val stopped = runCatching { active.stop() }.isSuccess
            runCatching { active.release() }
            stopped
        } else {
            true
        }
        recorder = null
        isRecording = false

        val recordedFile = activeAudioFile
        val validFile = keepFile && stoppedOk && recordedFile != null && recordedFile.length() > 0L
        if (validFile && mediaDrafts.size < StashRepository.MAX_MEDIA_ATTACHMENTS) {
            mediaDrafts.add(
                MediaDraft(
                    type = ItemType.AUDIO,
                    internalPath = recordedFile.absolutePath,
                    label = strings.voiceAttached(formatDuration(recordingSeconds))
                )
            )
            activeAudioFile = null
            recordingSeconds = 0
        } else {
            recordedFile?.delete()
            activeAudioFile = null
            recordingSeconds = 0
            if (keepFile && !stoppedOk) {
                captureError = strings.shortRecordingErr
            }
        }
    }

    fun startRecording() {
        if (mediaDrafts.size >= StashRepository.MAX_MEDIA_ATTACHMENTS) {
            captureError = strings.mediaLimitErr
            return
        }
        captureError = null
        activeAudioFile?.delete()
        val targetFile = createAudioFile()
        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        runCatching {
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(targetFile.absolutePath)
                prepare()
                start()
            }
            recorder = newRecorder
            activeAudioFile = targetFile
            recordingSeconds = 0
            isRecording = true
        }.onFailure {
            runCatching { newRecorder.release() }
            targetFile.delete()
            activeAudioFile = null
            isRecording = false
            captureError = strings.recorderStartErr
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000L)
            recordingSeconds++
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopAndReleaseRecorder(keepFile = false)
            if (!savedSuccessfully && !isSaving) {
                mediaDrafts.forEach { draft ->
                    val path = draft.internalPath
                    if (path != null && path !in existingPaths) {
                        File(path).delete()
                    }
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(StashRepository.MAX_MEDIA_ATTACHMENTS)
    ) { uris ->
        if (uris.isNotEmpty()) appendPickedUris(uris, ItemType.IMAGE)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(StashRepository.MAX_MEDIA_ATTACHMENTS)
    ) { uris ->
        if (uris.isNotEmpty()) appendPickedUris(uris, ItemType.VIDEO)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) appendPickedUris(uris, ItemType.AUDIO)
    }

    fun handleCameraResult(success: Boolean, type: ItemType) {
        val capturedFile = pendingCameraFile
        pendingCameraFile = null
        if (success && capturedFile != null && capturedFile.exists() && capturedFile.length() > 0L) {
            if (mediaDrafts.size < StashRepository.MAX_MEDIA_ATTACHMENTS) {
                val baseLabel = if (type == ItemType.VIDEO) strings.videoAttached else strings.photoAttached
                mediaDrafts.add(
                    MediaDraft(
                        type = type,
                        internalPath = capturedFile.absolutePath,
                        label = "$baseLabel ${nextMediaIndex++}"
                    )
                )
                captureError = null
            } else {
                capturedFile.delete()
                captureError = strings.mediaLimitErr
            }
        } else {
            capturedFile?.delete()
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> handleCameraResult(success, ItemType.IMAGE) }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success -> handleCameraResult(success, ItemType.VIDEO) }

    fun launchSystemCamera(isVideo: Boolean) {
        if (mediaDrafts.size >= StashRepository.MAX_MEDIA_ATTACHMENTS) {
            captureError = strings.mediaLimitErr
            return
        }
        val targetFile = createCameraFile(isVideo)
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
        }.getOrNull()
        if (uri == null) {
            targetFile.delete()
            captureError = strings.cameraUnavailableErr
            return
        }
        pendingCameraFile = targetFile
        runCatching {
            if (isVideo) recordVideoLauncher.launch(uri) else takePhotoLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile = null
            targetFile.delete()
            captureError = strings.cameraUnavailableErr
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            captureError = strings.micPermissionErr
        }
    }

    val canAddMoreMedia = mediaDrafts.size < StashRepository.MAX_MEDIA_ATTACHMENTS
    val canSave = when (mode) {
        CaptureMode.TASK -> title.isNotBlank()
        CaptureMode.NOTE -> title.isNotBlank() ||
            content.isNotBlank() ||
            mediaDrafts.isNotEmpty()
    } && !isRecording && !isSaving

    ModalBottomSheet(
        onDismissRequest = {
            if (!isSaving) {
                stopAndReleaseRecorder(keepFile = false)
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = StashColors.SurfaceSolid,
        shape = RoundedCornerShape(topStart = StashRadii.SheetTop, topEnd = StashRadii.SheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .animateContentSize(animationSpec = tween(durationMillis = 200))
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        !isEditMode -> strings.quickCaptureTitle
                        mode == CaptureMode.TASK -> strings.editTaskTitle
                        else -> strings.editNoteTitle
                    },
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )

                if (!isEditMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CaptureMode.entries.forEach { option ->
                            val active = mode == option
                            val chipShape = RoundedCornerShape(StashRadii.Chip)
                            val chipBg by animateColorAsState(
                                targetValue = if (active) StashColors.AccentSoftBg else StashColors.SurfaceMuted,
                                animationSpec = tween(150),
                                label = "capture_mode_bg"
                            )
                            val chipBorder by animateColorAsState(
                                targetValue = if (active) StashColors.AccentPrimary else StashColors.BorderSubtle,
                                animationSpec = tween(150),
                                label = "capture_mode_border"
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(chipShape)
                                    .background(chipBg, chipShape)
                                    .border(BorderStroke(1.dp, chipBorder), chipShape)
                                    .clickable(role = Role.Tab) { mode = option }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.label(strings),
                                    style = StashTextStyles.LabelMuted,
                                    color = if (active) StashColors.AccentPrimary else StashColors.TextSecondaryOnAmbient
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LabeledCaptureTextField(
                label = if (mode == CaptureMode.TASK) strings.taskTitleLabel else strings.noteTitleLabel,
                value = title,
                onValueChange = { title = it },
                placeholder = if (mode == CaptureMode.TASK) strings.taskTitleHint else strings.noteTitleHint,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            LabeledCaptureTextField(
                label = if (mode == CaptureMode.TASK) strings.extraNotesLabel else strings.noteContentLabel,
                value = content,
                onValueChange = { content = it },
                placeholder = strings.captureContentHint,
                minLines = if (mode == CaptureMode.NOTE) 3 else 2,
                maxLines = 6
            )

            AnimatedVisibility(
                visible = mode == CaptureMode.TASK,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.category,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val selected = selectedCategoryId == category.id
                            val chipShape = RoundedCornerShape(StashRadii.Chip)
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(chipShape)
                                    .background(
                                        if (selected) StashColors.AccentSoftBg else StashColors.SurfaceMuted,
                                        chipShape
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (selected) StashColors.AccentPrimary else StashColors.BorderSubtle
                                        ),
                                        chipShape
                                    )
                                    .clickable(role = Role.Checkbox) {
                                        selectedCategoryId = if (selected) null else category.id
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryColorDot(color = Color(category.colorHex), sizeDp = 8.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = category.name,
                                    style = StashTextStyles.LabelMuted,
                                    color = if (selected) StashColors.AccentPrimary else StashColors.TextPrimary
                                )
                            }
                        }

                        val newCategoryShape = RoundedCornerShape(StashRadii.Chip)
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(newCategoryShape)
                                .background(StashColors.SurfaceMuted, newCategoryShape)
                                .border(
                                    BorderStroke(1.dp, StashColors.AccentPrimary.copy(alpha = 0.45f)),
                                    newCategoryShape
                                )
                                .clickable(role = Role.Button) {
                                    categoryDialogError = null
                                    showNewCategoryDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_plus_rounded),
                                contentDescription = null,
                                tint = StashColors.AccentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.newCategory,
                                style = StashTextStyles.LabelMuted,
                                color = StashColors.AccentPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.subTasksLabel,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CaptureSurfaceField(
                            value = subTaskDraft,
                            onValueChange = { subTaskDraft = it },
                            placeholder = strings.addStepHint,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { appendSubTask() }),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = ::appendSubTask,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(StashRadii.Chip))
                                .background(StashColors.AccentSoftBg)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_plus_rounded),
                                contentDescription = strings.addSubTaskA11y,
                                tint = StashColors.AccentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    subTasks.forEachIndexed { index, item ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(StashRadii.Chip))
                                .background(StashColors.SurfaceMuted)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = StashTextStyles.BodyText,
                                color = StashColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { subTasks.removeAt(index) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_close_rounded),
                                    contentDescription = strings.deleteSubTaskA11y,
                                    tint = StashColors.TextSecondaryOnAmbient,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.deadlineLabel,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val today = remember { LocalDate.now() }
                    val todayEndMs = remember(today) { StashRepository.endOfLocalDayMillis(today) }
                    val tomorrowEndMs = remember(today) {
                        StashRepository.endOfLocalDayMillis(today.plusDays(1))
                    }
                    val customDateLabel = remember(selectedDueAt, todayEndMs, tomorrowEndMs, strings.locale) {
                        val due = selectedDueAt
                        if (due != null && due != todayEndMs && due != tomorrowEndMs) {
                            Instant.ofEpochMilli(due)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                                .format(DateTimeFormatter.ofPattern("d MMM", strings.locale))
                        } else {
                            null
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeadlinePresetChip(
                            label = strings.noDeadline,
                            selected = selectedDueAt == null,
                            onClick = { selectedDueAt = null }
                        )
                        DeadlinePresetChip(
                            label = strings.today,
                            selected = selectedDueAt == todayEndMs,
                            onClick = { selectedDueAt = todayEndMs }
                        )
                        DeadlinePresetChip(
                            label = strings.tomorrowLabel,
                            selected = selectedDueAt == tomorrowEndMs,
                            onClick = { selectedDueAt = tomorrowEndMs }
                        )
                        DeadlinePresetChip(
                            label = customDateLabel ?: strings.pickDateLabel,
                            selected = customDateLabel != null,
                            onClick = { showDatePicker = true }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaActionButton(
                    iconRes = R.drawable.ic_image_rounded,
                    label = strings.mediaPhoto,
                    active = mediaDrafts.any { it.type == ItemType.IMAGE },
                    enabled = canAddMoreMedia && !isRecording,
                    onClick = { pendingMediaSourceType = ItemType.IMAGE },
                    modifier = Modifier.weight(1f)
                )
                MediaActionButton(
                    iconRes = R.drawable.ic_video_rounded,
                    label = strings.mediaVideo,
                    active = mediaDrafts.any { it.type == ItemType.VIDEO },
                    enabled = canAddMoreMedia && !isRecording,
                    onClick = { pendingMediaSourceType = ItemType.VIDEO },
                    modifier = Modifier.weight(1f)
                )
                MediaActionButton(
                    iconRes = R.drawable.ic_mic_rounded,
                    label = if (isRecording) formatDuration(recordingSeconds) else strings.mediaVoice,
                    active = isRecording || mediaDrafts.any { it.type == ItemType.AUDIO },
                    isAlert = isRecording,
                    enabled = isRecording || canAddMoreMedia,
                    onClick = {
                        if (isRecording) {
                            stopAndReleaseRecorder(keepFile = true)
                        } else {
                            pendingMediaSourceType = ItemType.AUDIO
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (mediaDrafts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.attachmentsCount(mediaDrafts.size, StashRepository.MAX_MEDIA_ATTACHMENTS),
                    style = StashTextStyles.MonoMeta,
                    color = StashColors.TextSecondaryOnAmbient
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mediaDrafts.forEachIndexed { index, draft ->
                        AttachmentChip(
                            label = draft.label.ifBlank { draft.type.name },
                            onRemove = {
                                val removed = mediaDrafts.removeAt(index)
                                val path = removed.internalPath
                                if (path != null && path !in existingPaths) {
                                    File(path).delete()
                                }
                                captureError = null
                            }
                        )
                    }
                }
            }

            if (captureError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = captureError.orEmpty(),
                    style = StashTextStyles.LabelMuted,
                    color = StashColors.StatusOverdueText
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val resolvedType = when {
                        mode == CaptureMode.TASK -> ItemType.TASK
                        mediaDrafts.any { it.type == ItemType.VIDEO } -> ItemType.VIDEO
                        mediaDrafts.any { it.type == ItemType.IMAGE } -> ItemType.IMAGE
                        mediaDrafts.any { it.type == ItemType.AUDIO } -> ItemType.AUDIO
                        else -> ItemType.TEXT
                    }
                    isSaving = true
                    captureError = null
                    val targetItem = editingItem
                    if (targetItem != null) {
                        onUpdate(
                            targetItem,
                            resolvedType,
                            title,
                            content,
                            mediaDrafts.toList(),
                            if (mode == CaptureMode.TASK) selectedCategoryId else null,
                            if (mode == CaptureMode.TASK) subTasks.toList() else emptyList(),
                            if (mode == CaptureMode.TASK) selectedDueAt else null
                        ) { success ->
                            isSaving = false
                            if (success) {
                                savedSuccessfully = true
                            } else {
                                captureError = strings.saveLocalErr
                            }
                        }
                    } else {
                        onSave(
                            resolvedType,
                            title,
                            content,
                            mediaDrafts.toList(),
                            if (mode == CaptureMode.TASK) selectedCategoryId else null,
                            if (mode == CaptureMode.TASK) subTasks.map { it.title } else emptyList(),
                            if (mode == CaptureMode.TASK) selectedDueAt else null
                        ) { success ->
                            isSaving = false
                            if (success) {
                                savedSuccessfully = true
                            } else {
                                captureError = strings.saveLocalErr
                            }
                        }
                    }
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(StashRadii.TaskCard),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StashColors.AccentSolid,
                    contentColor = Color.White,
                    disabledContainerColor = StashColors.BorderSubtle,
                    disabledContentColor = StashColors.TextSecondaryOnAmbient
                )
            ) {
                AnimatedContent(
                    targetState = when {
                        isSaving -> strings.saving
                        isEditMode -> strings.saveChangesCta
                        mode == CaptureMode.TASK -> strings.saveTaskCta
                        else -> strings.saveNoteCta
                    },
                    label = "save_cta_label"
                ) { buttonLabel ->
                    Text(
                        text = buttonLabel,
                        style = StashTextStyles.TaskTitle
                    )
                }
            }
        }
    }

    pendingMediaSourceType?.let { mediaType ->
        val isVideo = mediaType == ItemType.VIDEO
        val isAudio = mediaType == ItemType.AUDIO
        AlertDialog(
            onDismissRequest = { pendingMediaSourceType = null },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = when (mediaType) {
                        ItemType.VIDEO -> strings.mediaVideo
                        ItemType.AUDIO -> strings.mediaVoice
                        else -> strings.mediaPhoto
                    },
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(StashRadii.Chip))
                            .background(StashColors.AccentSoftBg)
                            .clickable(role = Role.Button) {
                                pendingMediaSourceType = null
                                if (isAudio) {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        startRecording()
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                } else {
                                    launchSystemCamera(isVideo = isVideo)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(
                                id = when (mediaType) {
                                    ItemType.VIDEO -> R.drawable.ic_video_rounded
                                    ItemType.AUDIO -> R.drawable.ic_mic_rounded
                                    else -> R.drawable.ic_image_rounded
                                }
                            ),
                            contentDescription = null,
                            tint = StashColors.AccentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (mediaType) {
                                ItemType.VIDEO -> strings.recordVideoOption
                                ItemType.AUDIO -> strings.recordVoiceOption
                                else -> strings.takePhotoOption
                            },
                            style = StashTextStyles.TaskTitle,
                            color = StashColors.AccentPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(StashRadii.Chip))
                            .background(StashColors.SurfaceMuted)
                            .clickable(role = Role.Button) {
                                pendingMediaSourceType = null
                                when (mediaType) {
                                    ItemType.VIDEO -> videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                    ItemType.AUDIO -> audioPicker.launch(arrayOf("audio/*"))
                                    else -> photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_folder_note_rounded),
                            contentDescription = null,
                            tint = StashColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isAudio) strings.chooseFileManagerOption else strings.chooseGalleryOption,
                            style = StashTextStyles.TaskTitle,
                            color = StashColors.TextPrimary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingMediaSourceType = null }) {
                    Text(strings.cancel, color = StashColors.TextSecondaryOnAmbient)
                }
            }
        )
    }

    if (showNewCategoryDialog) {
        CategoryEditorDialog(
            dialogTitle = strings.addCategoryTitle,
            isSubmitting = isCreatingCategory,
            errorMessage = categoryDialogError,
            onDismiss = {
                showNewCategoryDialog = false
                categoryDialogError = null
            },
            onConfirm = { name, colorHex ->
                isCreatingCategory = true
                categoryDialogError = null
                onCreateCategory(name, colorHex) { result ->
                    isCreatingCategory = false
                    val newCategoryId = result.getOrNull()
                    when {
                        result.isFailure -> {
                            categoryDialogError = strings.categorySaveErr
                        }
                        newCategoryId != null && newCategoryId > 0L -> {
                            selectedCategoryId = newCategoryId
                            showNewCategoryDialog = false
                        }
                        else -> {
                            categoryDialogError = strings.categoryDuplicateErr
                        }
                    }
                }
            }
        )
    }

    if (showDatePicker) {
        val todayStartUtcMs = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val initialMillis = selectedDueAt?.let { due ->
            Instant.ofEpochMilli(due)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis >= todayStartUtcMs
            }
        )
        val pickerColors = DatePickerDefaults.colors(containerColor = StashColors.SurfaceSolid)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedDate = Instant.ofEpochMilli(utcMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            selectedDueAt = StashRepository.endOfLocalDayMillis(pickedDate)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.save, color = StashColors.AccentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel, color = StashColors.TextPrimary)
                }
            }
        ) {
            DatePicker(state = datePickerState, colors = pickerColors)
        }
    }
}

@Composable
private fun DeadlinePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    Row(
        modifier = Modifier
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
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = StashTextStyles.LabelMuted,
            color = if (selected) StashColors.AccentPrimary else StashColors.TextPrimary
        )
    }
}

@Composable
private fun MediaActionButton(
    iconRes: Int,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAlert: Boolean = false
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    val bg = when {
        isAlert -> StashColors.StatusOverdueSoftBg
        active -> StashColors.AccentSoftBg
        else -> StashColors.SurfaceMuted
    }
    val fg = when {
        !enabled -> StashColors.TextSecondaryOnAmbient
        isAlert -> StashColors.StatusOverdueText
        active -> StashColors.AccentPrimary
        else -> StashColors.TextPrimary
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(bg, shape)
            .border(BorderStroke(1.dp, if (active && enabled) fg else StashColors.BorderSubtle), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = if (isAlert) StashTextStyles.MonoMeta else StashTextStyles.LabelMuted,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AttachmentChip(
    label: String,
    onRemove: () -> Unit
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(StashColors.AccentSoftBg, shape)
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = StashTextStyles.MonoMeta,
            color = StashColors.AccentPrimary
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_close_rounded),
                contentDescription = StashCopy.removeAttachmentA11y,
                tint = StashColors.AccentPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
private fun LabeledCaptureTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = StashTextStyles.LabelMuted,
            color = StashColors.TextSecondaryOnAmbient
        )
        Spacer(modifier = Modifier.height(6.dp))
        CaptureSurfaceField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines
        )
    }
}

@Composable
private fun CaptureSurfaceField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) StashColors.AccentPrimary else StashColors.BorderSubtle,
        animationSpec = tween(durationMillis = 150),
        label = "capture_field_border"
    )
    val shape = RoundedCornerShape(StashRadii.TaskCard)

    // External static labels above borderless OutlinedTextField prevent floating label notches over SurfaceMuted.
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, borderColor), shape),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = shape,
        interactionSource = interactionSource,
        textStyle = StashTextStyles.BodyText,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = StashColors.SurfaceMuted,
            unfocusedContainerColor = StashColors.SurfaceMuted,
            focusedTextColor = StashColors.TextPrimary,
            unfocusedTextColor = StashColors.TextPrimary,
            cursorColor = StashColors.AccentPrimary
        ),
        placeholder = {
            Text(
                text = placeholder,
                style = StashTextStyles.BodyText,
                color = StashColors.TextSecondaryOnAmbient
            )
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions
    )
}
