package com.stash.app.data.media

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MediaStorageHelper(context: Context) {
    private val appContext = context.applicationContext
    private val mediaDir: File = File(appContext.filesDir, "stash_media").apply { mkdirs() }

    suspend fun copyUriToInternalStorage(
        uri: Uri,
        prefix: String = "media",
        fallbackExt: String = "bin"
    ): String? = withContext(Dispatchers.IO) {
        val ext = resolveExtension(uri, fallbackExt)
        mediaDir.mkdirs()
        val destFile = File(mediaDir, "${prefix}_${UUID.randomUUID()}.$ext")
        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { stream ->
                destFile.outputStream().use { out ->
                    stream.copyTo(out)
                }
            }
            destFile.absolutePath
        } catch (_: Exception) {
            destFile.delete()
            null
        }
    }

    fun createAudioFile(): File {
        mediaDir.mkdirs()
        return File(mediaDir, "voice_${UUID.randomUUID()}.m4a")
    }

    fun createCameraFile(isVideo: Boolean): File {
        mediaDir.mkdirs()
        val prefix = if (isVideo) "vid" else "cam"
        val ext = if (isVideo) "mp4" else "jpg"
        return File(mediaDir, "${prefix}_${UUID.randomUUID()}.$ext")
    }

    fun deleteFileIfInternal(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val target = File(path).canonicalFile
            val root = mediaDir.canonicalFile
            if (target.path.startsWith(root.path + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }

    private fun resolveExtension(uri: Uri, fallbackExt: String): String {
        val mime = appContext.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val raw = fromMime ?: MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        val cleaned = raw.orEmpty().filter { it.isLetterOrDigit() }.lowercase().take(8)
        return cleaned.ifEmpty { fallbackExt }
    }
}
