package app.studypod.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.localDay
import app.studypod.core.PickKind
import app.studypod.core.newId
import app.studypod.design.Desk
import app.studypod.design.Finish
import app.studypod.design.LcdTheme
import app.studypod.design.LocalType
import app.studypod.design.Occasion
import app.studypod.design.PixelPresets
import app.studypod.design.PixelScene
import app.studypod.design.PlacedSticker
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.SkinPresets
import app.studypod.design.StickerCatalog
import app.studypod.design.StickerPack
import app.studypod.design.Trim
import app.studypod.design.colors
import app.studypod.design.drawSticker
import app.studypod.design.toArgbLong
import app.studypod.design.toColor
import app.studypod.ui.Chip
import app.studypod.ui.Field
import app.studypod.ui.Icon
import app.studypod.ui.PodIcon
import app.studypod.ui.ScreenHeader
import app.studypod.ui.SlideBar
import app.studypod.ui.Text
import app.studypod.ui.TextButton
import app.studypod.ui.cuttingMat
import app.studypod.ui.device.MAX_STICKER_SCALE
import app.studypod.ui.device.MIN_STICKER_SCALE
import app.studypod.ui.device.MiniHeight
import app.studypod.ui.device.MiniWidth
import app.studypod.ui.device.PodBody
import app.studypod.ui.device.PodMiniature
import app.studypod.ui.device.stickerAt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Tab(val title: String) {
    Presets(Strings.TAB_PRESETS), Body(Strings.TAB_BODY), Colors(Strings.TAB_COLORS), Stickers(Strings.TAB_STICKERS),
    Trims(Strings.TAB_TRIM), Charm(Strings.TAB_CHARM), Screen(Strings.TAB_SCREEN), Engraving(Strings.TAB_ENGRAVING),
}

/** Decorating the player. Every change shows at once on the player above the tools. */
@Composable
fun WorkshopScreen(graph: AppGraph, onDone: () -> Unit) {
    val skin by graph.settings.skin.collectAsState()
    var tab by remember { mutableStateOf(Tab.Presets) }
    var selected by remember { mutableStateOf<String?>(null) }
    val followsSeason by graph.settings.followsSeason.collectAsState()
    var undo by remember { mutableStateOf<(() -> Unit)?>(null) }
    val change: ((Skin) -> Skin) -> Unit = { graph.settings.previewSkin(it(graph.settings.skin.value)) }
    // The phone may close the app without warning, so the design is also stored while it is being made.
    LaunchedEffect(skin, followsSeason) {
        delay(1_000)
        graph.settings.saveSkin()
    }
    fun editSticker(id: String, edit: (PlacedSticker) -> PlacedSticker) = change { current ->
        current.copy(stickers = current.stickers.map { if (it.id == id) edit(it) else it })
    }

    Column(Modifier.fillMaxSize().cuttingMat().windowInsetsPadding(WindowInsets.statusBars)) {
        ScreenHeader(Strings.WORKSHOP, onDone) { TextButton(Strings.DONE, Desk.butter, onDone, icon = PodIcon.Check) }
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                // Over the whole area and not on each sticker: a sticker is too small for two fingers.
                stickerGestures(
                    stickers = { graph.settings.skin.value.stickers },
                    selected = { selected },
                    onSelect = {
                        selected = it
                        if (it != null) tab = Tab.Stickers
                    },
                    onChange = ::editSticker,
                )
            },
            Alignment.Center,
        ) {
            PodMiniature(maxHeight - PreviewMargin) { shape ->
                PodBody(
                    skin, graph.settings::photoPath, shape,
                    selectedSticker = selected,
                ) { SampleLcd(skin.lcd, it) }
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Desk.paper)
                .imePadding().windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                Arrangement.spacedBy(8.dp),
            ) { Tab.entries.forEach { Chip(it.title, tab == it, { tab = it }) } }
            Column(Modifier.fillMaxWidth().height(286.dp).verticalScroll(rememberScrollState()).padding(horizontal = if (tab == Tab.Presets) 4.dp else 16.dp)) {
                when (tab) {
                    Tab.Presets -> Presets(
                        graph, skin, followsSeason,
                        onUndo = undo?.let { restore -> { restore(); undo = null } },
                        onChoose = { preset ->
                            // The first tap keeps the user's own design. Trying more presets must not replace it.
                            if (undo == null) undo = if (followsSeason) graph.settings::followSeason else { { graph.settings.previewSkin(skin) } }
                            selected = null
                            if (preset == null) graph.settings.followSeason() else change { preset }
                        },
                    )
                    Tab.Body -> BodyTools(skin, change)
                    Tab.Colors -> ColorTools(skin, change)
                    Tab.Stickers -> StickerTools(graph, skin, selected, { selected = it }, change, ::editSticker)
                    Tab.Trims -> TrimTools(skin, change)
                    Tab.Charm -> CharmTools(skin, change)
                    Tab.Screen -> ScreenTools(skin, change)
                    Tab.Engraving -> {
                        Field(Strings.ENGRAVING_LABEL, skin.engraving, { text ->
                            change { it.copy(engraving = text.take(Strings.ENGRAVING_LIMIT)) }
                        })
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private val PreviewMargin = 18.dp

private suspend fun PointerInputScope.stickerGestures(
    stickers: () -> List<PlacedSticker>,
    selected: () -> String?,
    onSelect: (String?) -> Unit,
    onChange: (String, (PlacedSticker) -> PlacedSticker) -> Unit,
) = awaitEachGesture {
    val height = size.height - PreviewMargin.toPx()
    val body = Size(height * (MiniWidth / MiniHeight), height)
    val corner = Offset((size.width - body.width) / 2, (size.height - body.height) / 2)
    val down = awaitFirstDown()
    val touched = stickerAt(stickers(), down.position - corner, body, 22.dp.toPx())
    if (touched != null) onSelect(touched)
    val target = touched ?: selected()
    var used = touched != null
    do {
        val event = awaitPointerEvent()
        val twoFingers = event.changes.count { it.pressed } > 1
        if (target != null && (touched != null || twoFingers)) {
            used = true
            val pan = event.calculatePan()
            val zoom = event.calculateZoom()
            val turn = event.calculateRotation()
            onChange(target) {
                it.copy(
                    x = (it.x + pan.x / body.width).coerceIn(0f, 1f),
                    y = (it.y + pan.y / body.height).coerceIn(0f, 1f),
                    scale = (it.scale * zoom).coerceIn(MIN_STICKER_SCALE, MAX_STICKER_SCALE),
                    rotation = it.rotation + turn,
                )
            }
            event.changes.forEach { it.consume() }
        }
    } while (event.changes.any { it.pressed })
    if (!used) onSelect(null)
}

/** A presets card shows the real player, so what the user taps is what they get. */
@Composable
private fun Presets(graph: AppGraph, skin: Skin, followsSeason: Boolean, onUndo: (() -> Unit)?, onChoose: (Skin?) -> Unit) {
    val season = Occasion.on(localDay(graph.platform.now(), graph.platform.utcOffset)).preset
    if (onUndo != null) TextButton(Strings.UNDO_PRESET, Desk.tomato, onUndo, icon = PodIcon.Back)
    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PresetCard(graph, Strings.FOLLOW_SEASON, season.skin, followsSeason) { onChoose(null) } }
        items(PixelPresets + SkinPresets + Occasion.entries.map { it.preset }) { preset ->
            PresetCard(graph, preset.name, preset.skin, !followsSeason && preset.skin == skin) { onChoose(preset.skin) }
        }
    }
}

@Composable
private fun PresetCard(graph: AppGraph, name: String, skin: Skin, chosen: Boolean, onChoose: () -> Unit) {
    Column(
        Modifier.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onChoose)
            .semantics { selected = chosen }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PodMiniature(212.dp) { shape ->
            PodBody(skin, graph.settings::photoPath, shape) { SampleLcd(skin.lcd, it) }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (chosen) Icon(PodIcon.Check, Desk.tomato, 14.dp)
            Text(name, LocalType.current.label, if (chosen) Desk.tomato else Desk.ink, align = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, LocalType.current.label, Desk.inkSoft, Modifier.padding(top = 6.dp, bottom = 8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(all: List<T>, chosen: T, name: (T) -> String, onChoose: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEach { Chip(name(it), it == chosen, { onChoose(it) }) }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun BodyTools(skin: Skin, change: ((Skin) -> Skin) -> Unit) {
    Section(Strings.BODY_SHAPE)
    Choices(PodModel.entries, skin.model, Strings::model) { model -> change { it.copy(model = model) } }
    Section(Strings.BODY_FINISH)
    Choices(Finish.entries, skin.finish, Strings::finish) { finish -> change { it.copy(finish = finish) } }
    if (skin.finish == Finish.Pixel) {
        Section(Strings.PIXEL_SCENE)
        Choices(PixelScene.entries, skin.scene, Strings::scene) { scene -> change { it.copy(scene = scene) } }
    }
}

private enum class Part(val title: String, val get: (Skin) -> Long, val set: (Skin, Long) -> Skin) {
    Body(Strings.PART_BODY, { it.body }, { skin, color -> skin.copy(body = color) }),
    BodyEnd(Strings.PART_BODY_END, { it.bodyEnd }, { skin, color -> skin.copy(bodyEnd = color) }),
    Wheel(Strings.PART_WHEEL, { it.wheel }, { skin, color -> skin.copy(wheel = color) }),
    WheelEnd(Strings.PART_WHEEL_END, { it.wheelEnd }, { skin, color -> skin.copy(wheelEnd = color) }),
    Button(Strings.PART_BUTTON, { it.button }, { skin, color -> skin.copy(button = color) }),
}

@Composable
private fun ColorTools(skin: Skin, change: ((Skin) -> Skin) -> Unit) {
    var part by remember { mutableStateOf(Part.Body) }
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        Part.entries.forEach { Chip(it.title, it == part, { part = it }) }
    }
    Spacer(Modifier.height(12.dp))
    ColorMixer(part.get(skin)) { color -> change { part.set(it, color) } }
}

private val swatches = listOf(
    0xFFFFFFFF, 0xFFF7F1E6, 0xFFC9C5BA, 0xFF8D949E, 0xFF23262B, 0xFFFFB8CF, 0xFFFF3D9A, 0xFFE0361B, 0xFFFF8A2B, 0xFFFFC23D,
    0xFFB6F02C, 0xFF3FAE5A, 0xFF1F5B4C, 0xFF35C7E8, 0xFF2F6BE0, 0xFF7E62D6, 0xFF2A2350, 0xFF7A4A2E,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorMixer(color: Long, onChange: (Long) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        swatches.forEachIndexed { index, swatch ->
            val chosen = swatch == color
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button) { onChange(swatch) }
                    .semantics { contentDescription = "${Strings.TAB_COLORS} ${index + 1}"; selected = chosen }
                    .padding(4.dp).border(if (chosen) 3.dp else 1.dp, if (chosen) Desk.ink else Desk.paperEdge, CircleShape)
                    .padding(if (chosen) 5.dp else 1.dp).background(swatch.toColor(), CircleShape),
            )
        }
    }
    Section(Strings.MIX_COLOR)
    // Kept here because grey has no hue: the slider would jump to zero when read back from the colour.
    var mix by remember { mutableStateOf(Hsv.of(color.toColor())) }
    if (mix.toColor().toArgbLong() != color) mix = Hsv.of(color.toColor())
    fun set(next: Hsv) {
        mix = next
        onChange(next.toColor().toArgbLong())
    }
    SlideBar(Strings.HUE, mix.hue / 360f, { set(mix.copy(hue = it * 360f)) }, track = Brush.horizontalGradient(List(13) { Color.hsv(it * 30f % 360f, 0.85f, 0.95f) }))
    SlideBar(
        Strings.SATURATION, mix.saturation, { set(mix.copy(saturation = it)) },
        track = Brush.horizontalGradient(listOf(Color.hsv(mix.hue, 0f, mix.value.coerceAtLeast(0.25f)), Color.hsv(mix.hue, 1f, mix.value.coerceAtLeast(0.25f)))),
    )
    SlideBar(
        Strings.BRIGHTNESS, mix.value, { set(mix.copy(value = it)) },
        track = Brush.horizontalGradient(listOf(Color.Black, Color.hsv(mix.hue, mix.saturation, 1f))),
    )
}

internal data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toColor(): Color = Color.hsv(hue.coerceIn(0f, 359.99f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))

    companion object {
        fun of(color: Color): Hsv {
            val max = maxOf(color.red, color.green, color.blue)
            val range = max - minOf(color.red, color.green, color.blue)
            val hue = when {
                range == 0f -> 0f
                max == color.red -> 60f * (((color.green - color.blue) / range).mod(6f))
                max == color.green -> 60f * ((color.blue - color.red) / range + 2)
                else -> 60f * ((color.red - color.green) / range + 4)
            }
            return Hsv(hue, if (max == 0f) 0f else range / max, max)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerTools(
    graph: AppGraph,
    skin: Skin,
    selected: String?,
    onSelect: (String?) -> Unit,
    change: ((Skin) -> Skin) -> Unit,
    edit: (String, (PlacedSticker) -> PlacedSticker) -> Unit,
) {
    val current = skin.stickers.find { it.id == selected }
    if (current != null) {
        SlideBar(
            Strings.STICKER_SIZE, (current.scale - MIN_STICKER_SCALE) / (MAX_STICKER_SCALE - MIN_STICKER_SCALE),
            { share -> edit(current.id) { it.copy(scale = MIN_STICKER_SCALE + share * (MAX_STICKER_SCALE - MIN_STICKER_SCALE)) } },
        )
        SlideBar(
            Strings.STICKER_TURN, ((current.rotation + 180f).mod(360f)) / 360f,
            { share -> edit(current.id) { it.copy(rotation = share * 360f - 180f) } },
        )
        Row {
            TextButton(Strings.STICKER_FRONT, Desk.ink, { change { it.copy(stickers = it.stickers - current + current) } }, icon = PodIcon.Up)
            TextButton(
                Strings.STICKER_DELETE, Desk.tomato,
                {
                    change { it.copy(stickers = it.stickers - current) }
                    onSelect(null)
                },
                icon = PodIcon.Trash,
            )
        }
    } else {
        Text(Strings.STICKER_HINT, LocalType.current.small, Desk.inkSoft, Modifier.padding(bottom = 6.dp))
    }

    fun add(art: String, photo: String? = null) {
        // New ones land next to each other below the screen instead of exactly on top of the last.
        val shift = skin.stickers.size % 5
        val sticker = PlacedSticker(newId(), art, 0.30f + shift * 0.10f, 0.47f + shift * 0.015f, photo = photo)
        change { it.copy(stickers = it.stickers + sticker) }
        onSelect(sticker.id)
    }
    TextButton(
        Strings.STICKER_PHOTO, Desk.ink,
        {
            graph.scope.launch {
                graph.platform.filePicker.pick(PickKind.Image, multiple = false).firstOrNull()?.let { file ->
                    graph.storage.take(file.path)?.let(graph.settings::addPhoto)?.let { add("photo", it) }
                }
            }
        },
        icon = PodIcon.Image,
    )
    StickerPack.entries.forEach { pack ->
        Section(pack.title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StickerCatalog.filter { it.pack == pack }.forEach { art ->
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Desk.paperEdge.copy(alpha = 0.55f))
                        .clickable(role = Role.Button) { add(art.id) }.semantics { contentDescription = art.name }.padding(9.dp),
                ) { Canvas(Modifier.fillMaxSize()) { drawSticker(art) } }
            }
        }
    }
}

@Composable
private fun TrimTools(skin: Skin, change: ((Skin) -> Skin) -> Unit) {
    Choices(Trim.entries, skin.trim, Strings::trim) { trim -> change { it.copy(trim = trim) } }
    if (skin.trim != Trim.None) {
        Section(Strings.TRIM_COLOR)
        ColorMixer(skin.trimColor) { color -> change { it.copy(trimColor = color) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharmTools(skin: Skin, change: ((Skin) -> Skin) -> Unit) {
    Chip(Strings.NO_CHARM, skin.charm == null, { change { it.copy(charm = null) } })
    Spacer(Modifier.height(10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StickerCatalog.forEach { art ->
            val chosen = art.id == skin.charm
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(if (chosen) Desk.ink else Desk.paperEdge.copy(alpha = 0.55f))
                    .clickable(role = Role.Button) { change { it.copy(charm = art.id) } }
                    .semantics { contentDescription = art.name; this.selected = chosen }.padding(9.dp),
            ) { Canvas(Modifier.fillMaxSize()) { drawSticker(art) } }
        }
    }
}

@Composable
private fun ScreenTools(skin: Skin, change: ((Skin) -> Skin) -> Unit) {
    LcdTheme.entries.forEach { theme ->
        val colors = theme.colors
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { change { it.copy(lcd = theme) } }
                .semantics { selected = theme == skin.lcd },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.size(64.dp, 42.dp).clip(RoundedCornerShape(5.dp)).border(2.dp, Desk.ink, RoundedCornerShape(5.dp)).padding(2.dp)) {
                Box(Modifier.fillMaxWidth().height(10.dp).background(colors.bar, RectangleShape))
                Box(Modifier.fillMaxWidth().height(13.dp).background(colors.selection, RectangleShape))
                Box(Modifier.fillMaxWidth().weight(1f).background(colors.background, RectangleShape))
            }
            Spacer(Modifier.width(14.dp))
            Text(Strings.lcd(theme), LocalType.current.heading, Desk.ink, Modifier.weight(1f))
            if (theme == skin.lcd) Icon(PodIcon.Check, Desk.ink, 20.dp)
        }
    }
}
