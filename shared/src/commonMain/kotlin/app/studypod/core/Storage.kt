package app.studypod.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.IOException
import okio.Path

/** Small JSON documents plus the folders that hold media and covers. */
class Storage(val fs: FileSystem, private val root: Path) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _failed = MutableStateFlow(false)

    /** True while the last attempt to save something did not work. */
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    val mediaDir: Path = root / "media"
    val artDir: Path = root / "art"

    init {
        fs.createDirectories(mediaDir)
        fs.createDirectories(artDir)
    }

    fun <T> read(name: String, serializer: KSerializer<T>): T? {
        val file = root / name
        if (!fs.exists(file)) return null
        return try {
            json.decodeFromString(serializer, fs.read(file) { readUtf8() })
        } catch (_: SerializationException) {
            keepUnreadable(file)
            null
        } catch (_: IllegalArgumentException) {
            keepUnreadable(file)
            null
        }
    }

    /** Writes to a second file first, so a crash midway never leaves half a document. */
    fun <T> write(name: String, serializer: KSerializer<T>, value: T): Boolean = guarded {
        val temp = root / "$name.tmp"
        fs.write(temp) { writeUtf8(json.encodeToString(serializer, value)) }
        fs.atomicMove(temp, root / name)
    }

    fun writeBytes(target: Path, bytes: ByteArray): Boolean = guarded { fs.write(target) { write(bytes) } }

    /** Reads a file the user picked and removes the copy. Null when it cannot be read. */
    fun take(path: Path): ByteArray? {
        var bytes: ByteArray? = null
        guarded { bytes = fs.read(path) { readByteArray() } }
        delete(path)
        return bytes
    }

    /** A full phone must not close the app. The user is told through [failed] instead. */
    private fun guarded(action: () -> Unit): Boolean {
        val worked = try {
            action()
            true
        } catch (_: IOException) {
            false
        }
        _failed.value = !worked
        return worked
    }

    fun delete(path: Path) {
        try {
            fs.delete(path, mustExist = false)
        } catch (_: IOException) {
            // The file is only wasted space at this point; the library no longer refers to it.
        }
    }

    fun remove(name: String) = delete(root / name)

    /** Moves a damaged document aside instead of overwriting it with an empty one. */
    private fun keepUnreadable(file: Path) {
        fs.atomicMove(file, file.parent!! / "${file.name}.damaged")
    }
}
