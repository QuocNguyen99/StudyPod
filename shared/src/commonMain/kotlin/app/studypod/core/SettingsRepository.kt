package app.studypod.core

import app.studypod.design.Skin
import app.studypod.design.SkinPresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.Path

class SettingsRepository(private val storage: Storage) {
    private val _settings = MutableStateFlow(storage.read(SETTINGS, Settings.serializer()) ?: Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _skin = MutableStateFlow(storage.read(SKIN, Skin.serializer()) ?: SkinPresets.first().skin)
    val skin: StateFlow<Skin> = _skin.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        if (next == _settings.value) return
        storage.write(SETTINGS, Settings.serializer(), next)
        _settings.value = next
    }

    /** Shows a change at once, without storing it. */
    fun previewSkin(skin: Skin) {
        _skin.value = skin
    }

    fun saveSkin() {
        storage.write(SKIN, Skin.serializer(), _skin.value)
    }

    /** Only when the user leaves the workshop: until then an undo may still need the pictures. */
    fun removeUnusedPhotos() {
        val used = _skin.value.stickers.mapNotNull { it.photo }.toSet()
        storage.fs.list(storage.artDir)
            .filter { it.name.startsWith(PHOTO_PREFIX) && it.name !in used }
            .forEach(storage::delete)
    }

    /** Null when the picture cannot be saved. */
    fun addPhoto(bytes: ByteArray): String? {
        val name = "$PHOTO_PREFIX${newId()}.img"
        return name.takeIf { storage.writeBytes(storage.artDir / name, bytes) }
    }

    fun photoPath(name: String): Path = storage.artDir / name

    private companion object {
        const val SETTINGS = "settings.json"
        const val SKIN = "skin.json"
        const val PHOTO_PREFIX = "photo-"
    }
}
