package com.stash.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.util.LruCache
import android.widget.MediaController
import android.widget.VideoView
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stash.app.R
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteMediaEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLConnection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

private object BitmapMemoryCache {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        if (bitmap.byteCount <= 8 * 1024 * 1024) {
            cache.put(key, bitmap)
        }
    }
}

fun decodeSampledBitmap(file: File, reqSizePx: Int): Bitmap? {
    if (!file.exists()) return null
    val cacheKey = "${file.absolutePath}@${reqSizePx}@${file.lastModified()}"
    BitmapMemoryCache.get(cacheKey)?.let { return it }
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var inSampleSize = 1
        while (bounds.outWidth / (inSampleSize * 2) >= reqSizePx &&
            bounds.outHeight / (inSampleSize * 2) >= reqSizePx
        ) {
            inSampleSize *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        )?.also { decoded ->
            BitmapMemoryCache.put(cacheKey, decoded)
        }
    }.getOrNull()
}

fun loadVideoThumbnail(file: File): Bitmap? {
    if (!file.exists()) return null
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

fun isVideoPath(path: String, itemType: ItemType): Boolean {
    if (itemType == ItemType.VIDEO) return true
    val mime = URLConnection.guessContentTypeFromName(path) ?: return false
    return mime.startsWith("video/")
}

@Composable
fun CategoryColorDot(
    color: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 6.dp
) {
    val outlineModifier = if (color.luminance() < 0.08f) {
        Modifier.border(0.75.dp, StashColors.TextSecondary.copy(alpha = 0.65f), CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(color, CircleShape)
            .then(outlineModifier)
    )
}

@Composable
fun CategoryBadgeChip(
    category: CategoryEntity,
    modifier: Modifier = Modifier,
    backgroundColor: Color = StashColors.SurfaceSolid
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(StashRadii.Chip))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryColorDot(color = Color(category.colorHex), sizeDp = 6.dp)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = category.name,
            style = StashTextStyles.LabelMuted,
            color = StashColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TaskAgeBadge(
    createdAt: Long,
    nowMs: Long,
    modifier: Modifier = Modifier,
    defaultBg: Color = StashColors.SurfaceSolid
) {
    val strings = StashCopy
    val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - createdAt).coerceAtLeast(0L))
    val ageText = when {
        ageDays >= 7 -> strings.overdueAgeSuffix(ageDays)
        ageDays == 0L -> strings.today
        else -> "${ageDays}d"
    }
    val (badgeBg, badgeFg) = when {
        ageDays >= 7 -> StashColors.StatusOverdueSoftBg to StashColors.StatusOverdueText
        ageDays >= 5 -> StashColors.StatusWarningSoftBg to StashColors.StatusWarningText
        else -> defaultBg to StashColors.TextSecondaryOnAmbient
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(StashRadii.Chip))
            .background(badgeBg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = ageText,
            style = StashTextStyles.MonoMeta,
            color = badgeFg
        )
    }
}

@Composable
fun TaskDeadlineBadge(
    dueAt: Long,
    nowMs: Long,
    modifier: Modifier = Modifier,
    defaultBg: Color = StashColors.SurfaceSolid
) {
    val strings = StashCopy
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val dueDate = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate()
    val formattedDate = remember(dueDate, strings.locale) {
        dueDate.format(DateTimeFormatter.ofPattern("d MMM", strings.locale))
    }
    val label = when {
        dueDate == today -> strings.dueTodayBadge
        dueDate == today.plusDays(1) -> strings.dueTomorrowBadge
        else -> strings.dueDateBadge(formattedDate)
    }
    val (badgeBg, badgeFg) = when {
        dueAt < nowMs || dueDate.isBefore(today) ->
            StashColors.StatusOverdueSoftBg to StashColors.StatusOverdueText
        !dueDate.isAfter(today.plusDays(1)) ->
            StashColors.StatusWarningSoftBg to StashColors.StatusWarningText
        else -> defaultBg to StashColors.AccentPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(StashRadii.Chip))
            .background(badgeBg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = StashTextStyles.MonoMeta,
            color = badgeFg
        )
    }
}

@Composable
fun MediaAttachmentList(
    mediaItems: List<NoteMediaEntity>,
    modifier: Modifier = Modifier
) {
    if (mediaItems.isEmpty()) return
    val visualItems = remember(mediaItems) {
        mediaItems.filter { it.type == ItemType.IMAGE || it.type == ItemType.VIDEO }
    }
    val audioItems = remember(mediaItems) {
        mediaItems.filter { it.type == ItemType.AUDIO }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (visualItems.size) {
            0 -> Unit
            1 -> {
                val single = visualItems.first()
                MediaAttachmentCard(
                    mediaPath = single.filePath,
                    itemType = single.type,
                    fixedHeightDp = 220.dp,
                    fitContent = false
                )
            }
            2 -> MediaGridRow(items = visualItems, ratio = 1f)
            3 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaGridRow(items = visualItems.take(2), ratio = 4f / 3f)
                    val last = visualItems[2]
                    MediaAttachmentCard(
                        mediaPath = last.filePath,
                        itemType = last.type,
                        fixedAspectRatio = 16f / 9f
                    )
                }
            }
            4 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaGridRow(items = visualItems.take(2), ratio = 1f)
                    MediaGridRow(items = visualItems.drop(2), ratio = 1f)
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaGridRow(items = visualItems.take(2), ratio = 4f / 3f)
                    MediaGridRow(items = visualItems.drop(2), ratio = 1f)
                }
            }
        }

        audioItems.forEach { audio ->
            AudioMiniPlayer(audioPath = audio.filePath)
        }
    }
}

@Composable
private fun MediaGridRow(
    items: List<NoteMediaEntity>,
    ratio: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { media ->
            key("${media.id}_${media.filePath}") {
                MediaAttachmentCard(
                    mediaPath = media.filePath,
                    itemType = media.type,
                    fixedAspectRatio = ratio,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun MediaAttachmentCard(
    mediaPath: String,
    itemType: ItemType,
    modifier: Modifier = Modifier,
    fixedHeightDp: Dp = 220.dp,
    fixedAspectRatio: Float? = null,
    fitContent: Boolean = true
) {
    val strings = StashCopy
    val file = remember(mediaPath) { File(mediaPath) }
    val isVideo = remember(mediaPath, itemType) { isVideoPath(mediaPath, itemType) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = mediaPath, key2 = isVideo) {
        value = withContext(Dispatchers.IO) {
            if (isVideo) loadVideoThumbnail(file) else decodeSampledBitmap(file, reqSizePx = 720)
        }
    }

    val loaded = thumbnail
    val boxSizeModifier = if (fixedAspectRatio != null) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(fixedAspectRatio)
    } else {
        Modifier
            .fillMaxWidth()
            .height(fixedHeightDp)
    }

    val shape = RoundedCornerShape(StashRadii.TaskCard)
    Box(
        modifier = modifier
            .then(boxSizeModifier)
            .clip(shape)
            .background(StashColors.SurfaceMuted, shape)
            .clickable(enabled = file.exists(), role = Role.Button) {
                showPreviewDialog = true
            }
            .semantics {
                contentDescription = if (isVideo) strings.playVideoA11y else strings.previewPhotoA11y
            },
        contentAlignment = Alignment.Center
    ) {
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = if (fixedAspectRatio != null || !fitContent) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(
                    id = if (isVideo) R.drawable.ic_video_rounded else R.drawable.ic_image_rounded
                ),
                contentDescription = null,
                tint = StashColors.TextSecondaryOnAmbient,
                modifier = Modifier.size(28.dp)
            )
        }

        if (isVideo) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xC70F172A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_play_rounded),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showPreviewDialog) {
        if (isVideo) {
            VideoPlayerDialog(
                videoFile = file,
                onDismiss = { showPreviewDialog = false }
            )
        } else {
            ImagePreviewDialog(
                imageFile = file,
                onDismiss = { showPreviewDialog = false }
            )
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(StashRadii.TaskCard))
            .background(StashColors.StatusOverdueSoftBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = StashTextStyles.LabelMuted,
            color = StashColors.StatusOverdueText,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDismiss) {
            Text(StashCopy.close, color = StashColors.StatusOverdueText)
        }
    }
}

@Composable
fun AudioMiniPlayer(
    audioPath: String,
    modifier: Modifier = Modifier
) {
    val strings = StashCopy
    val file = remember(audioPath) { File(audioPath) }
    var player by remember(audioPath) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(audioPath) { mutableStateOf(false) }
    var durationMs by remember(audioPath) { mutableIntStateOf(0) }
    var positionMs by remember(audioPath) { mutableIntStateOf(0) }
    var playbackError by remember(audioPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(audioPath) {
        if (!file.exists()) {
            playbackError = strings.audioMissingErr
            return@LaunchedEffect
        }
        var prepared: MediaPlayer? = null
        try {
            prepared = withContext(Dispatchers.IO) {
                MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    prepare()
                }
            }
            durationMs = prepared.duration.coerceAtLeast(0)
            prepared.setOnCompletionListener { mp ->
                isPlaying = false
                positionMs = 0
                runCatching { mp.seekTo(0) }
            }
            player = prepared
            prepared = null
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            playbackError = strings.audioLoadErr
        } finally {
            runCatching { prepared?.release() }
        }
    }

    LaunchedEffect(player, isPlaying) {
        val active = player ?: return@LaunchedEffect
        while (isPlaying) {
            positionMs = runCatching { active.currentPosition }.getOrDefault(0)
            delay(250L)
        }
    }

    DisposableEffect(player) {
        val active = player
        onDispose {
            runCatching {
                if (active?.isPlaying == true) active.stop()
                active?.release()
            }
        }
    }

    val shape = RoundedCornerShape(StashRadii.Chip)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(StashColors.SurfaceMuted, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (playbackError != null) {
            Text(
                text = playbackError.orEmpty(),
                style = StashTextStyles.LabelMuted,
                color = StashColors.StatusOverdueText
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val active = player ?: return@IconButton
                        if (isPlaying) {
                            runCatching { active.pause() }
                            isPlaying = false
                        } else {
                            runCatching { active.start() }
                                .onSuccess { isPlaying = true }
                                .onFailure { playbackError = strings.audioPlayErr }
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StashColors.AccentSoftBg)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isPlaying) R.drawable.ic_pause_rounded else R.drawable.ic_play_rounded
                        ),
                        contentDescription = if (isPlaying) strings.pauseAudioA11y else strings.playAudioA11y,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val progress = if (durationMs > 0) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = StashColors.AccentPrimary,
                        trackColor = StashColors.BorderSubtle
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.voiceNoteTitle,
                            style = StashTextStyles.LabelMuted,
                            color = StashColors.TextPrimary
                        )
                        Text(
                            text = "${formatMillis(positionMs)} / ${formatMillis(durationMs)}",
                            style = StashTextStyles.MonoMeta,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImagePreviewDialog(
    imageFile: File,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    val loadState by produceState<Pair<Boolean, Bitmap?>>(
        initialValue = true to null,
        key1 = imageFile.absolutePath
    ) {
        val decoded = withContext(Dispatchers.IO) { decodeSampledBitmap(imageFile, reqSizePx = 1440) }
        value = false to decoded
    }

    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val maxDialogHeight = with(LocalDensity.current) { (containerHeightPx * 0.82f).toDp() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(StashRadii.BentoCard),
            color = StashColors.SurfaceSolid
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentAlignment = Alignment.Center
                ) {
                    val (isLoading, loaded) = loadState
                    when {
                        isLoading -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = StashColors.AccentPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.loadingPhoto,
                                style = StashTextStyles.BodyText,
                                color = StashColors.TextSecondaryOnAmbient
                            )
                        }

                        loaded != null -> Image(
                            bitmap = loaded.asImageBitmap(),
                            contentDescription = strings.previewPhotoA11y,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(StashRadii.TaskCard))
                        )

                        else -> Text(
                            text = strings.photoLoadErr,
                            style = StashTextStyles.BodyText,
                            color = StashColors.StatusOverdueText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.close, color = StashColors.AccentPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerDialog(
    videoFile: File,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    var hasError by remember { mutableStateOf(false) }
    var videoAspectRatio by remember(videoFile) { mutableFloatStateOf(16f / 9f) }
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val maxDialogHeight = with(LocalDensity.current) { (containerHeightPx * 0.82f).toDp() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(StashRadii.BentoCard),
            color = StashColors.SurfaceSolid
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasError) {
                        Text(
                            text = strings.videoPlayErr,
                            style = StashTextStyles.BodyText,
                            color = StashColors.StatusOverdueText
                        )
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(videoFile))
                                    setOnPreparedListener { mp ->
                                        if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                                            videoAspectRatio = (mp.videoWidth.toFloat() / mp.videoHeight.toFloat())
                                                .coerceIn(0.56f, 1.9f)
                                        }
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        hasError = true
                                        true
                                    }
                                }
                            },
                            onRelease = { it.stopPlayback() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxDialogHeight - 104.dp)
                                .aspectRatio(videoAspectRatio, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(StashRadii.TaskCard))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.close, color = StashColors.AccentPrimary)
                    }
                }
            }
        }
    }
}

private fun formatMillis(ms: Int): String {
    val totalSecs = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSecs / 60, totalSecs % 60)
}

val CATEGORY_COLOR_SWATCHES = listOf(
    0xFF2563EBL,
    0xFFEF4444L,
    0xFFF59E0BL,
    0xFF059669L,
    0xFF7C3AEDL,
    0xFF0F172AL
)

fun argbLongToHexLabel(colorHex: Long): String =
    String.format(Locale.US, "#%06X", colorHex and 0xFFFFFFL)

fun hsvToArgbLong(hue: Float, saturation: Float = 0.78f, value: Float = 0.85f): Long {
    val color = Color.hsv(
        hue = hue.coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        value = value.coerceIn(0f, 1f)
    )
    return color.toArgb().toLong() and 0xFFFFFFFFL
}

fun argbLongToHsvTriple(colorHex: Long): Triple<Float, Float, Float> {
    val r = ((colorHex shr 16) and 0xFF) / 255f
    val g = ((colorHex shr 8) and 0xFF) / 255f
    val b = (colorHex and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta < 1e-5f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val saturation = if (max < 1e-5f) 0f else delta / max
    return Triple(hue, saturation, max)
}

private val HUE_SPECTRUM_COLORS = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    dialogTitle: String,
    initialName: String = "",
    initialColorHex: Long = CATEGORY_COLOR_SWATCHES.first(),
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    val strings = StashCopy
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var selectedColor by rememberSaveable(initialColorHex) { mutableLongStateOf(initialColorHex) }
    val initialHsv = remember(initialColorHex) { argbLongToHsvTriple(initialColorHex) }
    var hue by rememberSaveable(initialColorHex) { mutableFloatStateOf(initialHsv.first) }
    var brightness by rememberSaveable(initialColorHex) { mutableFloatStateOf(initialHsv.third.coerceIn(0.25f, 0.95f)) }
    val activeSaturation = argbLongToHsvTriple(selectedColor).second.let { if (it < 0.05f) 0.72f else it }
    val previewShape = RoundedCornerShape(StashRadii.Chip)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = dialogTitle,
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                    label = { Text(strings.categoryNameLabel, style = StashTextStyles.LabelMuted) },
                    placeholder = { Text(strings.categoryNameHint, style = StashTextStyles.BodyText) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.badgeColorLabel,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(previewShape)
                            .background(StashColors.SurfaceMuted, previewShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryColorDot(color = Color(selectedColor), sizeDp = 10.dp)
                        Text(
                            text = name.trim().ifEmpty { strings.colorPreviewFallback },
                            style = StashTextStyles.MonoMeta,
                            color = StashColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CATEGORY_COLOR_SWATCHES.forEach { hex ->
                        val active = selectedColor == hex
                        val swatchColor = Color(hex)
                        val checkTint = if (swatchColor.luminance() > 0.35f) {
                            StashColors.TextPrimary
                        } else {
                            Color.White
                        }
                        val inactiveBorder = if (swatchColor.luminance() < 0.08f) {
                            StashColors.TextSecondary.copy(alpha = 0.65f)
                        } else {
                            StashColors.BorderSubtle
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) {
                                    selectedColor = hex
                                    val (h, _, v) = argbLongToHsvTriple(hex)
                                    hue = h
                                    brightness = v.coerceIn(0.25f, 0.95f)
                                }
                                .semantics {
                                    contentDescription = "Pilih warna ${argbLongToHexLabel(hex)}"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor, CircleShape)
                                    .border(
                                        BorderStroke(
                                            if (active) 2.5.dp else 1.dp,
                                            if (active) StashColors.TextPrimary else inactiveBorder
                                        ),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check_rounded),
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.customColorLabel,
                            style = StashTextStyles.LabelMuted,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                        Text(
                            text = argbLongToHexLabel(selectedColor),
                            style = StashTextStyles.MonoMeta,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }

                    GradientColorSlider(
                        value = hue,
                        valueRange = 0f..360f,
                        gradientColors = HUE_SPECTRUM_COLORS,
                        description = strings.customColorLabel,
                        onValueChange = { nextHue ->
                            hue = nextHue
                            selectedColor = hsvToArgbLong(hue, activeSaturation, brightness)
                        }
                    )

                    val darkTone = Color(hsvToArgbLong(hue, activeSaturation, 0.25f))
                    val brightTone = Color(hsvToArgbLong(hue, activeSaturation, 0.95f))
                    GradientColorSlider(
                        value = brightness,
                        valueRange = 0.25f..0.95f,
                        gradientColors = listOf(darkTone, brightTone),
                        description = strings.customColorLabel,
                        onValueChange = { nextBrightness ->
                            brightness = nextBrightness
                            selectedColor = hsvToArgbLong(hue, activeSaturation, brightness)
                        }
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = StashTextStyles.BodyText,
                        color = StashColors.StatusOverdueText
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(strings.cancel, color = StashColors.TextPrimary)
            }
        },
        confirmButton = {
            val canConfirm = name.isNotBlank() && !isSubmitting
            TextButton(
                enabled = canConfirm,
                onClick = { onConfirm(name.trim(), selectedColor) }
            ) {
                Text(
                    text = if (isSubmitting) strings.saving else strings.save,
                    color = if (canConfirm) StashColors.AccentPrimary else StashColors.TextSecondaryOnAmbient
                )
            }
        }
    )
}

@Composable
private fun GradientColorSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    gradientColors: List<Color>,
    description: String,
    onValueChange: (Float) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient(gradientColors))
                .border(BorderStroke(0.5.dp, StashColors.BorderSubtle), RoundedCornerShape(5.dp))
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
            colors = SliderDefaults.colors(
                thumbColor = StashColors.TextPrimary,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent
            )
        )
    }
}

@Composable
fun AnimatedSquircleCheckbox(
    checked: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    boxSizeDp: Int = 22,
    touchTargetDp: Int = 48
) {
    val shape = RoundedCornerShape(StashRadii.Squircle)
    val fillColor by animateColorAsState(
        targetValue = if (checked) StashColors.AccentSolid else StashColors.SurfaceSolid,
        animationSpec = tween(durationMillis = 180),
        label = "checkbox_fill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) StashColors.AccentSolid else StashColors.TextSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "checkbox_border"
    )
    val tapScale = remember { Animatable(1f) }
    var lastChecked by remember { mutableStateOf(checked) }

    LaunchedEffect(checked) {
        if (checked != lastChecked) {
            lastChecked = checked
            tapScale.snapTo(0.84f)
            tapScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = modifier
            .size(touchTargetDp.dp)
            .clip(shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .scale(tapScale.value)
                .size(boxSizeDp.dp)
                .clip(shape)
                .background(fillColor, shape)
                .border(BorderStroke(1.5.dp, borderColor), shape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = scaleIn(initialScale = 0.55f, animationSpec = tween(160)) + fadeIn(tween(140)),
                exit = scaleOut(targetScale = 0.55f, animationSpec = tween(120)) + fadeOut(tween(100))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check_rounded),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((boxSizeDp - 8).dp)
                )
            }
        }
    }
}

@Composable
fun animatedTaskTitleColor(completed: Boolean): Color {
    val color by animateColorAsState(
        targetValue = if (completed) StashColors.TextSecondaryOnAmbient else StashColors.TextPrimary,
        animationSpec = tween(durationMillis = 180),
        label = "task_title_color"
    )
    return color
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyStatePanel(
    @DrawableRes iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    centered: Boolean = false,
    containerColor: Color = StashColors.SurfaceSolid,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StashRadii.TaskCard),
        color = containerColor
    ) {
        if (centered) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(StashColors.AccentSoftBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    style = StashTextStyles.TaskTitle,
                    color = StashColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient,
                        textAlign = TextAlign.Center
                    )
                }

                val hasActions = (primaryActionLabel != null && onPrimaryAction != null) ||
                    (secondaryActionLabel != null && onSecondaryAction != null)
                if (hasActions) {
                    Spacer(modifier = Modifier.height(14.dp))
                    EmptyStateActions(
                        primaryActionLabel = primaryActionLabel,
                        onPrimaryAction = onPrimaryAction,
                        secondaryActionLabel = secondaryActionLabel,
                        onSecondaryAction = onSecondaryAction,
                        centered = true
                    )
                }
            }
            return@Surface
        }

        Column(modifier = Modifier.padding(if (subtitle != null) 18.dp else 14.dp)) {
            Row(
                verticalAlignment = if (subtitle != null) Alignment.Top else Alignment.CenterVertically
            ) {
                val badgeSize = if (subtitle != null) 44.dp else 36.dp
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(RoundedCornerShape(if (subtitle != null) 12.dp else 10.dp))
                        .background(StashColors.AccentSoftBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(if (subtitle != null) 22.dp else 18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = StashTextStyles.TaskTitle,
                        color = StashColors.TextPrimary
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                }
            }

            val hasActions = (primaryActionLabel != null && onPrimaryAction != null) ||
                (secondaryActionLabel != null && onSecondaryAction != null)
            if (hasActions) {
                Spacer(modifier = Modifier.height(10.dp))
                EmptyStateActions(
                    primaryActionLabel = primaryActionLabel,
                    onPrimaryAction = onPrimaryAction,
                    secondaryActionLabel = secondaryActionLabel,
                    onSecondaryAction = onSecondaryAction,
                    centered = false,
                    modifier = Modifier.padding(start = 56.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyStateActions(
    primaryActionLabel: String?,
    onPrimaryAction: (() -> Unit)?,
    secondaryActionLabel: String?,
    onSecondaryAction: (() -> Unit)?,
    centered: Boolean,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (centered) 12.dp else 8.dp
    val arrangement = if (centered) {
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    } else {
        Arrangement.spacedBy(8.dp)
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = arrangement,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            TextButton(
                onClick = onSecondaryAction,
                contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 6.dp)
            ) {
                Text(
                    text = secondaryActionLabel,
                    style = StashTextStyles.LabelMuted,
                    color = StashColors.AccentPrimary
                )
            }
        }
        if (primaryActionLabel != null && onPrimaryAction != null) {
            TextButton(
                onClick = onPrimaryAction,
                contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 6.dp)
            ) {
                Text(
                    text = primaryActionLabel,
                    style = StashTextStyles.LabelMuted,
                    color = StashColors.AccentPrimary
                )
            }
        }
    }
}

@Composable
fun NoteDetailDialog(
    item: NoteWithDetails,
    onDismiss: () -> Unit,
    onEdit: (() -> Unit)? = null
) {
    val strings = StashCopy
    val note = item.note
    val formatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", strings.locale)
    }
    val formattedDate = remember(note.createdAt, strings.locale) {
        Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).format(formatter)
    }
    val orderedMedia = remember(item.mediaItems, note.mediaPath, note.audioPath) {
        item.orderedMediaItems()
    }
    val visualItems = remember(orderedMedia) {
        orderedMedia.filter { it.type == ItemType.IMAGE || it.type == ItemType.VIDEO }
    }
    val audioItems = remember(orderedMedia) {
        orderedMedia.filter { it.type == ItemType.AUDIO }
    }
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val maxDialogHeight = with(LocalDensity.current) { (containerHeightPx * 0.85f).toDp() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(24.dp),
            color = StashColors.SurfaceSolid,
            border = BorderStroke(1.dp, StashColors.BorderGlass)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(StashRadii.Chip))
                                .background(StashColors.AccentSoftBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = note.type.name,
                                style = StashTextStyles.MonoMeta,
                                color = StashColors.AccentPrimary
                            )
                        }
                        Text(
                            text = formattedDate,
                            style = StashTextStyles.MonoMeta,
                            color = StashColors.TextSecondaryOnAmbient,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_edit_rounded),
                                    contentDescription = strings.editItemA11y,
                                    tint = StashColors.AccentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close_rounded),
                                contentDescription = strings.close,
                                tint = StashColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item.category?.let { category ->
                        CategoryBadgeChip(
                            category = category,
                            backgroundColor = StashColors.SurfaceMuted
                        )
                    }

                    if (note.title.isNotBlank()) {
                        Text(
                            text = note.title,
                            style = StashTextStyles.ScreenTitle,
                            color = StashColors.TextPrimary
                        )
                    }

                    if (note.content.isNotBlank()) {
                        Text(
                            text = note.content,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextPrimary
                        )
                    }

                    if (visualItems.size == 1) {
                        val single = visualItems.first()
                        MediaAttachmentCard(
                            mediaPath = single.filePath,
                            itemType = single.type,
                            fixedHeightDp = 260.dp,
                            fitContent = true
                        )
                    } else if (visualItems.size > 1) {
                        val pagerState = rememberPagerState(pageCount = { visualItems.size })
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                pageSpacing = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { page ->
                                val media = visualItems[page]
                                MediaAttachmentCard(
                                    mediaPath = media.filePath,
                                    itemType = media.type,
                                    fixedHeightDp = 260.dp,
                                    fitContent = true
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(visualItems.size) { index ->
                                    val active = pagerState.currentPage == index
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(if (active) 18.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) StashColors.AccentPrimary else StashColors.BorderSubtle
                                            )
                                    )
                                }
                            }
                        }
                    }

                    audioItems.forEach { media ->
                        AudioMiniPlayer(audioPath = media.filePath)
                    }
                }
            }
        }
    }
}
