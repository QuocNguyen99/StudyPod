package app.studypod.ui.device

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.PlayerState
import app.studypod.core.QueueItem
import app.studypod.core.RepeatMode
import app.studypod.core.SessionState
import app.studypod.design.LcdColors
import app.studypod.design.LcdTheme
import app.studypod.design.LocalType
import app.studypod.design.colors
import app.studypod.formatTime
import app.studypod.ui.Artwork
import app.studypod.ui.Icon
import app.studypod.ui.PodIcon
import app.studypod.ui.Text
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sign

/** The lit area with its background, dot grid and glass, without any content of its own. */
@Composable
fun LcdPanel(theme: LcdTheme, modifier: Modifier = Modifier, content: @Composable (LcdColors) -> Unit) {
    val colors = theme.colors
    Box(
        modifier
            .background(Brush.verticalGradient(listOf(colors.background, colors.backgroundEnd)))
            .drawWithContent {
                drawContent()
                if (colors.mono) {
                    // The gaps between the dots of a passive display.
                    val step = 3.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(colors.background.copy(alpha = 0.20f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(colors.background.copy(alpha = 0.20f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.20f), Color.Transparent), endY = 7.dp.toPx()))
            },
    ) { content(colors) }
}

@Composable
fun Lcd(graph: AppGraph, navigator: PodNavigator, theme: LcdTheme, modifier: Modifier = Modifier) {
    val player by graph.player.state.collectAsState()
    val session by graph.session.state.collectAsState()
    val library by graph.library.library.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val still = remember { graph.platform.reduceMotion() }

    LcdPanel(theme, modifier) { colors ->
        Column(Modifier.fillMaxSize()) {
            StatusBar(navigator.title(navigator.entry.page), player, session, colors)
            AnimatedContent(
                targetState = navigator.entry,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (still) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val from = if (navigator.goingBack) -1 else 1
                        slideInHorizontally(tween(220)) { it * from } togetherWith slideOutHorizontally(tween(220)) { -it * from }
                    }
                },
            ) { entry ->
                when (entry.page) {
                    Page.NowPlaying -> NowPlaying(graph, player, navigator.mode, colors)
                    Page.Focus -> Focus(graph, player, session, colors, still)
                    Page.Timer -> Timer(settings.studyMinutes, colors)
                    Page.Covers -> Covers(graph, remember(library) { sleeves(library) }, entry.selected, colors, still)
                    else -> {
                        // The states are keys because the rows read them directly.
                        val rows = remember(entry, library, settings, player.current, player.shuffle, player.repeat, session is SessionState.Running) {
                            navigator.rows(entry.page)
                        }
                        ListPage(entry, rows, graph, player, colors, navigator::select)
                    }
                }
            }
        }
        SessionNotice(session, colors) { navigator.press(PodKey.Center) }
    }
}

private val LcdColors.style: TextStyle
    @Composable get() = if (pixel) LocalType.current.pixel else LocalType.current.heading

private val LcdColors.smallStyle: TextStyle
    @Composable get() = if (pixel) LocalType.current.pixelSmall else LocalType.current.small

@Composable
private fun StatusBar(title: String, player: PlayerState, session: SessionState, colors: LcdColors) {
    Row(
        Modifier.fillMaxWidth().height(28.dp)
            .background(Brush.verticalGradient(listOf(colors.background, colors.bar)))
            .drawBehind { drawLine(colors.text.copy(alpha = 0.28f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(62.dp)) {
            if (player.current != null) Icon(if (player.playing) PodIcon.Play else PodIcon.Pause, colors.barText, 13.dp)
        }
        Text(title, colors.smallStyle, colors.barText, Modifier.weight(1f), align = TextAlign.Center, maxLines = 1)
        Row(Modifier.width(62.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (session is SessionState.Running) {
                if (session.session.locked) Icon(PodIcon.Lock, colors.barText, 13.dp)
                Spacer(Modifier.width(4.dp))
                Text(formatTime(ceilSecond(session.remainingMs)), LocalType.current.pixelSmall, colors.barText, maxLines = 1)
            }
        }
    }
}

/** A countdown shows the second that is still running, so it reaches zero exactly at the end. */
internal fun ceilSecond(ms: Long): Long = ceil(ms / 1000.0).toLong() * 1000

@Composable
private fun ListPage(
    entry: PodNavigator.Entry, rows: List<PageRow>, graph: AppGraph, player: PlayerState, colors: LcdColors, onSelect: (Int) -> Unit,
) {
    if (rows.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(20.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(Strings.EMPTY_LIST, colors.style, colors.text, align = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            val hint = when (entry.page) {
                is Page.AddToPlaylist, Page.Playlists -> Strings.NO_PLAYLIST_HINT
                else -> Strings.EMPTY_LIBRARY_HINT
            }
            Text(hint, colors.smallStyle, colors.textSoft, align = TextAlign.Center)
        }
        return
    }
    val selected = entry.selected.coerceIn(rows.indices)
    Row(Modifier.fillMaxSize()) {
        val list = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, selected - 2))
        LaunchedEffect(selected) {
            // Move only when the selection leaves the visible rows, like the original menus.
            val visible = list.layoutInfo.visibleItemsInfo.filter {
                it.offset >= 0 && it.offset + it.size <= list.layoutInfo.viewportEndOffset
            }
            if (visible.isEmpty()) return@LaunchedEffect
            if (selected < visible.first().index) list.scrollToItem(selected)
            if (selected > visible.last().index) list.scrollToItem(maxOf(0, selected - visible.size + 1))
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), list) {
            itemsIndexed(rows) { index, row ->
                val current = row.track != null && (player.current as? QueueItem.Song)?.trackId == row.track.id
                ListRow(row, index == selected, current, colors) { onSelect(index) }
            }
        }
        if (entry.page == Page.Menu) MenuPicture(graph, player, colors, Modifier.weight(0.72f).fillMaxHeight())
    }
}

@Composable
private fun ListRow(row: PageRow, selected: Boolean, current: Boolean, colors: LcdColors, onClick: () -> Unit) {
    val ink = if (selected) colors.selectionText else colors.text
    Row(
        Modifier.fillMaxWidth().height(38.dp)
            .semantics { this.selected = selected }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .then(if (selected) Modifier.background(Brush.verticalGradient(listOf(colors.selection, colors.selectionEnd))) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.label, colors.style, ink, Modifier.weight(1f).then(if (selected) Modifier.basicMarquee() else Modifier), maxLines = 1)
        if (current) Icon(PodIcon.Volume, ink, 15.dp)
        if (row.detail == "✓") {
            Icon(PodIcon.Check, ink, 15.dp)
        } else if (row.detail.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(row.detail, colors.smallStyle, if (selected) ink else colors.textSoft, maxLines = 1)
        }
        if (row.opens) {
            Spacer(Modifier.width(4.dp))
            Icon(PodIcon.Forward, ink, 13.dp)
        }
    }
}

/** The right half of the first menu: the current cover, drifting slowly. */
@Composable
private fun MenuPicture(graph: AppGraph, player: PlayerState, colors: LcdColors, modifier: Modifier) {
    val track = graph.player.track(player.current)
    Box(
        modifier.clip(RoundedCornerShape(0.dp))
            .drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent), endX = 9.dp.toPx()))
            },
    ) {
        Artwork(track?.let(graph.library::artPath), coverSeed(graph, player), Modifier.fillMaxSize(), colors.text.takeIf { colors.mono })
    }
}

private fun coverSeed(graph: AppGraph, player: PlayerState): String = when (val item = player.current) {
    is QueueItem.Song -> graph.player.track(item)?.let { it.album.ifBlank { it.title } } ?: Strings.APP
    is QueueItem.Sound -> item.ambient.name
    null -> Strings.APP
}

@Composable
private fun NowPlaying(graph: AppGraph, player: PlayerState, mode: PlayingMode, colors: LcdColors) {
    val item = player.current
    if (item == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text(Strings.NOTHING_PLAYING, colors.style, colors.textSoft) }
        return
    }
    val track = graph.player.track(item)
    val title = track?.title ?: (item as? QueueItem.Sound)?.let { Strings.ambient(it.ambient) }.orEmpty()
    val artist = track?.artist?.ifBlank { Strings.UNKNOWN_ARTIST } ?: Strings.SOUNDS
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(Modifier.fillMaxHeight()) {
                val side = minOf(maxHeight, 148.dp)
                Cover(graph, player, colors, Modifier.size(side).align(Alignment.Center))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, colors.style, colors.text, Modifier.basicMarquee(), maxLines = 1)
                Text(artist, colors.smallStyle, colors.textSoft, maxLines = 1)
                if (!track?.album.isNullOrBlank()) Text(track.album, colors.smallStyle, colors.textSoft, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                if (player.error != null) {
                    Text(Strings.CANNOT_PLAY, colors.smallStyle, colors.text)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (player.queue.size > 1) Text("${player.index + 1}/${player.queue.size}", colors.smallStyle, colors.textSoft)
                        if (player.shuffle) {
                            Spacer(Modifier.width(8.dp))
                            Icon(PodIcon.Shuffle, colors.textSoft, 14.dp)
                        }
                        if (player.repeat != RepeatMode.Off) {
                            Spacer(Modifier.width(8.dp))
                            Icon(PodIcon.Repeat, colors.textSoft, 14.dp)
                            if (player.repeat == RepeatMode.One) Text("1", colors.smallStyle, colors.textSoft)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ModeStrip(player, mode, colors, loops = item is QueueItem.Sound)
    }
}

@Composable
private fun Cover(graph: AppGraph, player: PlayerState, colors: LcdColors, modifier: Modifier) {
    val track = graph.player.track(player.current)
    Artwork(
        track?.let(graph.library::artPath), coverSeed(graph, player),
        modifier.drawWithContent {
            drawContent()
            drawRect(colors.text.copy(alpha = 0.25f), style = Stroke(1.dp.toPx()))
        },
        colors.text.takeIf { colors.mono },
    )
}

/** The bar at the bottom always shows what the wheel changes right now. */
@Composable
private fun ModeStrip(player: PlayerState, mode: PlayingMode, colors: LcdColors, loops: Boolean) {
    Column(Modifier.fillMaxWidth().height(40.dp), Arrangement.Center) {
        when (mode) {
            PlayingMode.Volume -> Row(verticalAlignment = Alignment.CenterVertically) {
                if (loops) {
                    Icon(PodIcon.Volume, colors.text, 17.dp)
                    Spacer(Modifier.width(10.dp))
                    Bar(player.volume, colors, knob = true, Modifier.weight(1f))
                } else {
                    Column(Modifier.weight(1f)) {
                        Bar(share(player), colors, knob = false, Modifier.fillMaxWidth())
                        Times(player, colors)
                    }
                    Spacer(Modifier.width(14.dp))
                    Icon(PodIcon.Volume, colors.text, 15.dp)
                    Spacer(Modifier.width(5.dp))
                    VolumeSteps(player.volume, colors)
                }
            }
            PlayingMode.Scrub -> {
                Bar(share(player), colors, knob = true, Modifier.fillMaxWidth())
                Times(player, colors)
            }
            PlayingMode.Shuffle -> Choice(PodIcon.Shuffle, Strings.SHUFFLE, if (player.shuffle) Strings.ON else Strings.OFF, colors)
            PlayingMode.Repeat -> Choice(PodIcon.Repeat, Strings.REPEAT, Strings.repeat(player.repeat), colors)
        }
    }
}

private fun share(player: PlayerState) = if (player.durationMs <= 0) 0f else player.positionMs.toFloat() / player.durationMs

@Composable
private fun Times(player: PlayerState, colors: LcdColors) {
    Row(Modifier.fillMaxWidth().padding(top = 3.dp), Arrangement.SpaceBetween) {
        Text(formatTime(player.positionMs), LocalType.current.pixelSmall, colors.textSoft)
        Text("-" + formatTime(player.durationMs - player.positionMs), LocalType.current.pixelSmall, colors.textSoft)
    }
}

@Composable
private fun Choice(icon: PodIcon, label: String, value: String, colors: LcdColors) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(colors.bar).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, colors.barText, 16.dp)
        Spacer(Modifier.width(10.dp))
        Text(label, colors.smallStyle, colors.barText, Modifier.weight(1f))
        Text(value, colors.smallStyle, colors.barText)
    }
}

@Composable
private fun Bar(share: Float, colors: LcdColors, knob: Boolean, modifier: Modifier) {
    Box(
        modifier.height(14.dp).drawBehind {
            val height = 8.dp.toPx()
            val top = (size.height - height) / 2
            val corner = CornerRadius(if (colors.pixel) 0f else height / 2)
            drawRoundRect(colors.text.copy(alpha = 0.16f), Offset(0f, top), Size(size.width, height), corner)
            val filled = size.width * share.coerceIn(0f, 1f)
            drawRoundRect(Brush.verticalGradient(listOf(colors.selection, colors.selectionEnd)), Offset(0f, top), Size(filled, height), corner)
            if (knob) {
                val r = 6.dp.toPx()
                val at = Offset(filled.coerceIn(r, size.width - r), size.height / 2)
                drawCircle(colors.background, r, at)
                drawCircle(colors.selectionEnd, r * 0.72f, at)
            }
        },
    )
}

@Composable
private fun VolumeSteps(volume: Float, colors: LcdColors) {
    Box(
        Modifier.size(34.dp, 14.dp).drawBehind {
            val steps = 6
            val gap = size.width / steps
            repeat(steps) {
                val height = size.height * (0.30f + 0.70f * it / (steps - 1))
                val lit = volume > (it + 0.5f) / steps
                drawRect(
                    colors.text.copy(alpha = if (lit) 1f else 0.20f), Offset(it * gap, size.height - height), Size(gap * 0.62f, height),
                )
            }
        },
    )
}

/** The page a study session opens on: time left, a tape that winds along, and what is playing. */
@Composable
private fun Focus(graph: AppGraph, player: PlayerState, session: SessionState, colors: LcdColors, still: Boolean) {
    val running = session as? SessionState.Running
    val other = running?.session?.otherMusic?.takeIf { player.current == null }
    val type = LocalType.current
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(formatTime(ceilSecond(running?.remainingMs ?: 0)), type.pixelHuge, colors.text, maxLines = 1)
        TapeReels(
            running?.progress ?: 0f, tapeLength(running?.session?.minutes ?: 0), turning = (player.playing || other != null) && !still, colors.text, colors.background,
            Modifier.weight(1f).aspectRatio(1.72f, matchHeightConstraintsFirst = true),
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (running?.session?.locked == true) {
                Icon(PodIcon.Lock, colors.text, 14.dp)
                Spacer(Modifier.width(6.dp))
            }
            val item = player.current
            val playing = graph.player.track(item)?.title ?: (item as? QueueItem.Sound)?.let { Strings.ambient(it.ambient) }
                ?: other?.let(Strings::otherMusic)
            val status = if (running?.session?.locked == true) Strings.FOCUSING_LOCKED else Strings.FOCUSING
            Text(listOfNotNull(status, playing).joinToString(" · "), colors.smallStyle, colors.text, Modifier.basicMarquee(), maxLines = 1)
        }
    }
}

/** Winding up the tape for a session: the more minutes, the fuller the reel. */
@Composable
private fun Timer(minutes: Int, colors: LcdColors) {
    val type = LocalType.current
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(minutes.toString(), type.pixelHuge, colors.text, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text(Strings.MINUTES, colors.style, colors.textSoft, Modifier.padding(bottom = 12.dp))
        }
        TapeReels(0f, tapeLength(minutes), turning = false, colors.text, colors.background, Modifier.weight(1f).aspectRatio(1.72f, matchHeightConstraintsFirst = true))
        Spacer(Modifier.height(6.dp))
        Text(Strings.TIMER_HINT, colors.smallStyle, colors.text, maxLines = 1)
    }
}

/** Covers standing on a shelf. The middle one faces the user, the others turn away. */
@Composable
private fun Covers(graph: AppGraph, sleeves: List<Sleeve>, selected: Int, colors: LcdColors, still: Boolean) {
    if (sleeves.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(20.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(Strings.EMPTY_LIST, colors.style, colors.text)
            Text(Strings.EMPTY_LIBRARY_HINT, colors.smallStyle, colors.textSoft, align = TextAlign.Center)
        }
        return
    }
    val index = selected.coerceIn(sleeves.indices)
    val position by animateFloatAsState(index.toFloat(), if (still) snap() else spring(0.9f, 220f))
    Column(Modifier.fillMaxSize().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            val side = maxHeight * 0.80f
            val near = (index - 4).coerceAtLeast(0)..(index + 4).coerceAtMost(sleeves.lastIndex)
            for (i in near) {
                val sleeve = sleeves[i]
                val offset = i - position
                Column(
                    Modifier.zIndex(-abs(offset)).size(side, maxHeight)
                        .graphicsLayer {
                            val turned = offset.coerceIn(-1f, 1f)
                            translationX = side.toPx() * (turned * 0.70f + (abs(offset) - 1).coerceAtLeast(0f) * sign(offset) * 0.34f)
                            rotationY = -turned * 58f
                            val scale = 1f - abs(turned) * 0.14f
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 10f
                            transformOrigin = TransformOrigin(0.5f, 0.4f)
                        },
                ) {
                    val seed = sleeve.tracks.first().let { it.album.ifBlank { it.title } }
                    val art = graph.library.artPath(sleeve.tracks.first())
                    val ink = colors.text.takeIf { colors.mono }
                    Artwork(art, seed, Modifier.size(side), ink)
                    // Reflection on the shelf, fading into the background.
                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(0.dp))) {
                        Artwork(art, seed, Modifier.size(side).graphicsLayer { scaleY = -1f; alpha = 0.28f }, ink)
                    }
                }
            }
        }
        Text(sleeves[index].title, colors.style, colors.text, maxLines = 1)
        Text(sleeves[index].artist.ifBlank { Strings.UNKNOWN_ARTIST }, colors.smallStyle, colors.textSoft, maxLines = 1)
    }
}

/** Covers the screen while a stop is pending and after a session. */
@Composable
private fun SessionNotice(session: SessionState, colors: LcdColors, onTap: () -> Unit) {
    val (title, hint) = when {
        session is SessionState.Running && session.stoppingIn != null -> Strings.stoppingIn(session.stoppingIn) to Strings.STOP_HINT
        session is SessionState.Finished ->
            (if (session.completed) Strings.done(session.minutes) else Strings.stopped(session.minutes)) to Strings.DONE_HINT
        else -> return
    }
    Column(
        Modifier.fillMaxSize().background(colors.background.copy(alpha = 0.96f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap).padding(20.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text(title, LocalType.current.pixelLarge, colors.text, align = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(hint, colors.smallStyle, colors.textSoft, align = TextAlign.Center)
    }
}
