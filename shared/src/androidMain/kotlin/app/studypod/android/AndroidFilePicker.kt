package app.studypod.android

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import app.studypod.core.FilePicker
import app.studypod.core.PickKind
import app.studypod.core.PickedFile
import app.studypod.core.newId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath
import java.io.File
import java.io.IOException

/** The activity shows the system pickers and hands the result to [deliver]. */
class AndroidFilePicker(private val context: Context) : FilePicker {
    /** Set while an activity exists. */
    var show: ((kind: PickKind, multiple: Boolean) -> Unit)? = null
    private var waiting: CompletableDeferred<List<Uri>>? = null

    /** Returns false when nobody waits any more, because Android closed the app while the picker was open. */
    fun deliver(uris: List<Uri>): Boolean {
        val waiting = waiting ?: return false
        this.waiting = null
        return waiting.complete(uris)
    }

    override suspend fun pick(kind: PickKind, multiple: Boolean): List<PickedFile> {
        val show = show ?: return emptyList()
        waiting?.complete(emptyList())
        val chosen = CompletableDeferred<List<Uri>>().also { waiting = it }
        try {
            show(kind, multiple)
        } catch (e: ActivityNotFoundException) {
            Log.w("StudyPod", "This phone has no file picker", e)
            waiting = null
            return emptyList()
        }
        return copy(chosen.await(), kind)
    }

    suspend fun copy(uris: List<Uri>, kind: PickKind): List<PickedFile> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            try {
                if (kind == PickKind.Image) copyPicture(uri) else copySong(uri)
            } catch (e: IOException) {
                Log.w("StudyPod", "Cannot copy the chosen file", e)
                null
            } catch (e: SecurityException) {
                Log.w("StudyPod", "No access to the chosen file", e)
                null
            }
        }
    }

    private fun inbox() = File(context.cacheDir, "inbox").apply { mkdirs() }

    private fun copySong(uri: Uri): PickedFile? {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment ?: return null
        // The name comes from another app, so it is only shown and never used as a path.
        val target = File(inbox(), newId())
        context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use(input::copyTo) } ?: return null
        return PickedFile(target.toOkioPath(), name)
    }

    /** Stickers and covers are small on screen, so a photo of the camera's full size would only waste memory. */
    private fun copyPicture(uri: Uri): PickedFile {
        val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val factor = PICTURE_LIMIT / maxOf(info.size.width, info.size.height, 1).toFloat()
            if (factor < 1) {
                decoder.setTargetSize(
                    (info.size.width * factor).toInt().coerceAtLeast(1), (info.size.height * factor).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val target = File(inbox(), "${newId()}.png")
        target.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return PickedFile(target.toOkioPath(), target.name)
    }

    private companion object {
        const val PICTURE_LIMIT = 1024
    }
}
