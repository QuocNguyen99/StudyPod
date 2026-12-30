package app.studypod.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.studypod.core.AppGraph
import app.studypod.core.Track
import app.studypod.design.Desk
import app.studypod.design.PodTheme
import app.studypod.design.SkinPresets
import app.studypod.design.StickerCatalog
import app.studypod.design.drawSticker
import app.studypod.ui.App
import app.studypod.ui.AppNavigator
import app.studypod.ui.LocalPictures
import app.studypod.ui.Screen
import app.studypod.ui.device.Page
import app.studypod.ui.device.PodBody
import app.studypod.ui.screens.SampleLcd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.system.exitProcess

private const val SCALE = 2f

fun main(args: Array<String>) {
    val out = File(args[0]).apply { deleteRecursively(); mkdirs() }
    val dir = "${out.path}/work".toPath()
    runBlocking(Dispatchers.Swing) {
        val graph = AppGraph(previewServices(dir), CoroutineScope(SupervisorJob() + Dispatchers.Swing))
        val titles = listOf("Chiều mưa phùn", "Đèn bàn", "Quán quen", "Giấy nháp", "Sân thượng", "Ngõ nhỏ", "Tàu đêm", "Hạ trắng xóa", "Lofi số 9")
        graph.library.addTracks(
            titles.mapIndexed { i, title ->
                Track("t$i", title, listOf("Mây Thấp", "Nhà Bên", "Cà Phê Đá")[i % 3], listOf("Mùa ôn thi", "Căn gác", "")[i % 3], 150_000L + i * 13_000, "t$i.mp3")
            },
        )
        val list = graph.library.createPlaylist("Ôn thi cuối kỳ")
        listOf("t1", "t3", "t5").forEach { graph.library.setInPlaylist(list.id, it, true) }
        val nav = AppNavigator(graph)

        suspend fun shot(name: String, width: Int = 390, height: Int = 844, taps: List<Offset> = emptyList(), swipeTabs: Boolean = false) =
            scene(out, name, width, height, taps, swipeTabs) { App(graph, nav) }

        shot("desk")
        shot("desk-small", 360, 640)
        shot("desk-music", taps = listOf(Offset(200f, 490f)))
        shot("desk-lock", taps = listOf(Offset(200f, 547f)))
        SkinPresets.forEachIndexed { index, preset ->
            scene(out, "preset-$index", 390, 844) {
                PodBody(preset.skin, graph.settings::photoPath, Modifier.fillMaxSize()) { SampleLcd(preset.skin.lcd, it) }
            }
        }
        nav.openPod()
        shot("pod-menu")
        graph.player.playTracks(graph.library.library.value.tracks, 2)
        delay(100)
        nav.pod.open(Page.Menu)
        shot("pod-menu-playing")
        nav.pod.open(Page.NowPlaying)
        shot("pod-playing")
        nav.pod.open(Page.Songs)
        nav.pod.turn(5)
        shot("pod-songs")
        nav.pod.open(Page.Covers)
        nav.pod.turn(3)
        shot("pod-covers")
        graph.settings.previewSkin(SkinPresets[4].skin)
        nav.pod.open(Page.NowPlaying)
        shot("pod-brick")
        graph.settings.previewSkin(SkinPresets[5].skin)
        graph.platform.blocker.select(setOf("TikTok"))
        nav.startStudy()
        delay(300)
        shot("pod-focus")
        shot("pod-focus-small", 360, 640)
        graph.blockedNotice.value = "TikTok"
        shot("pod-blocked")
        graph.blockedNotice.value = null
        graph.session.requestStop()
        delay(100)
        shot("pod-stopping")
        delay(10_500)
        shot("pod-finished")
        graph.session.dismissResult()
        graph.startStudy()
        nav.open(Screen.Desk)
        shot("desk-running")
        nav.open(Screen.Library)
        shot("library")
        shot("library-song", taps = listOf(Offset(200f, 200f)))
        shot("library-playlist", taps = listOf(Offset(136f, 78f), Offset(150f, 140f)))
        nav.back()
        nav.open(Screen.Workshop)
        shot("workshop")
        val tabs = mapOf("body" to 128f, "colors" to 185f, "stickers" to 265f, "trims" to 340f)
        tabs.forEach { (name, x) -> shot("workshop-$name", taps = listOf(Offset(x, 524f))) }
        val lastTabs = mapOf("charm" to 137f, "screen" to 247f, "engraving" to 310f)
        lastTabs.forEach { (name, x) -> shot("workshop-$name", taps = listOf(Offset(x, 524f)), swipeTabs = true) }
        shot("workshop-selected", taps = listOf(Offset(110f, 455f)))
        nav.back()
        scene(out, "stickers", 720, 500) { Stickers() }
        scene(out, "icon-1024", 512, 512) { AppIcon() }
        FileSystem.SYSTEM.deleteRecursively(dir)
    }
    exitProcess(0)
}

private suspend fun scene(out: File, name: String, width: Int, height: Int, taps: List<Offset> = emptyList(), swipeTabs: Boolean = false, content: @Composable () -> Unit) {
    val scene = ImageComposeScene((width * SCALE).toInt(), (height * SCALE).toInt(), Density(SCALE)) {
        PodTheme { CompositionLocalProvider(LocalPictures provides null, content = content) }
    }
    // Fonts load asynchronously and animations need time to settle before the picture is taken.
    repeat(12) {
        scene.render(it * 200_000_000L)
        delay(25)
    }
    var time = 2_600L
    if (swipeTabs) {
        // Brings the last tabs of the workshop into view.
        scene.sendPointerEvent(PointerEventType.Press, Offset(360f, 524f) * SCALE, timeMillis = time, type = PointerType.Touch)
        repeat(20) {
            time += 16
            scene.sendPointerEvent(PointerEventType.Move, Offset(350f - it * 17f, 524f) * SCALE, timeMillis = time, type = PointerType.Touch)
            scene.render(time * 1_000_000)
        }
        time += 300
        scene.sendPointerEvent(PointerEventType.Release, Offset(27f, 524f) * SCALE, timeMillis = time, type = PointerType.Touch)
        repeat(10) {
            time += 100
            scene.render(time * 1_000_000)
        }
    }
    for (tap in taps) {
        scene.sendPointerEvent(PointerEventType.Press, tap * SCALE, timeMillis = time, type = PointerType.Touch)
        scene.render(time * 1_000_000)
        scene.sendPointerEvent(PointerEventType.Release, tap * SCALE, timeMillis = time + 40, type = PointerType.Touch)
        repeat(8) {
            time += 200
            scene.render(time * 1_000_000)
            delay(25)
        }
    }
    val image = scene.render((time + 400) * 1_000_000)
    withContext(Dispatchers.IO) { File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes) }
    scene.close()
}

@Composable
private fun Stickers() {
    Box(Modifier.fillMaxSize().background(Desk.mat).padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StickerCatalog.chunked(7).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { art -> Canvas(Modifier.size(88.dp)) { drawSticker(art) } }
                }
            }
        }
    }
}

/** The picture of the app icon, the same drawing as the Android vector. */
@Composable
private fun AppIcon() = Canvas(Modifier.fillMaxSize()) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF2A7561), Color(0xFF17483C))))
    // The Android drawing is 108 units wide, of which a launcher shows about the inner 72.
    val unit = size.width / 72f
    fun box(x: Float, y: Float, width: Float, height: Float, corner: Float, color: Brush) = drawRoundRect(
        color, Offset((x - 18) * unit, (y - 18) * unit), Size(width * unit, height * unit), CornerRadius(corner * unit),
    )
    val middle = Offset(36 * unit, 45.5f * unit)
    rotate(8f) {
        box(38f, 28f, 34f, 56f, 5f, SolidColor(Color.Black.copy(alpha = 0.25f)))
        box(37f, 25f, 34f, 56f, 5f, Brush.verticalGradient(listOf(Color(0xFFFFC65A), Color(0xFFFF9A2B))))
        box(41f, 29.5f, 26f, 17f, 1.5f, SolidColor(Color(0xFF17161C)))
        box(46f, 35f, 10f, 2.4f, 0.4f, SolidColor(Color(0xFFFFD45C)))
        box(46f, 39.4f, 16f, 2.4f, 0.4f, SolidColor(Color(0xFFFFD45C)))
        drawCircle(Color(0xFFFBF6E9), 12 * unit, middle)
        drawCircle(Color(0xFFE0361B), 4.8f * unit, middle)
    }
}
