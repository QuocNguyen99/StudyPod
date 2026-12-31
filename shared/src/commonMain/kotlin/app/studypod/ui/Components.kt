package app.studypod.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.design.Desk
import app.studypod.design.LocalType

@Composable
fun Text(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) = BasicText(
    text, modifier, style.copy(color = color, textAlign = align), overflow = TextOverflow.Ellipsis, maxLines = maxLines,
)

/** The green cutting mat every desk screen lies on. */
fun Modifier.cuttingMat(): Modifier = drawBehind {
    drawRect(Brush.radialGradient(listOf(Desk.mat, Desk.matDark), Offset(size.width * 0.35f, size.height * 0.2f), size.maxDimension))
    val step = 26.dp.toPx()
    var index = 0
    var x = 0f
    while (x < size.width) {
        drawLine(Desk.matLine.copy(alpha = if (index % 5 == 0) 0.22f else 0.09f), Offset(x, 0f), Offset(x, size.height), 1f)
        x += step
        index++
    }
    index = 0
    var y = 0f
    while (y < size.height) {
        drawLine(Desk.matLine.copy(alpha = if (index % 5 == 0) 0.22f else 0.09f), Offset(0f, y), Offset(size.width, y), 1f)
        y += step
        index++
    }
}

/** A thick key that sinks when pressed. */
@Composable
fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Desk.tomato,
    ink: Color = Color.White,
    icon: PodIcon? = null,
    enabled: Boolean = true,
) {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(80))
    Box(
        modifier.heightIn(min = 54.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .drawBehind {
                val corner = CornerRadius(14.dp.toPx())
                val depth = 5.dp.toPx()
                val face = Size(size.width, size.height - depth)
                drawRoundRect(color, Offset(0f, depth), face, corner)
                drawRoundRect(Color.Black.copy(alpha = 0.32f), Offset(0f, depth), face, corner)
                val top = Offset(0f, depth * 0.8f * sink)
                drawRoundRect(color, top, face, corner)
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), top.y, top.y + face.height * 0.5f), top, face, corner)
            }
            .clickable(touches, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 18.dp, bottom = 5.dp),
        Alignment.Center,
    ) {
        Row(
            Modifier.graphicsLayer { translationY = 4.dp.toPx() * sink },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, ink, 20.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, LocalType.current.heading, ink, align = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun TextButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, icon: PodIcon? = null) {
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, color, 19.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, LocalType.current.heading, color, maxLines = 1)
    }
}

@Composable
fun IconButton(icon: PodIcon, label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) { Icon(icon, color) }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(PodIcon.Back, Strings.BACK, Desk.onMat, onBack)
        Text(title, LocalType.current.pixelLarge, Desk.onMat, Modifier.weight(1f).semantics { heading() }, maxLines = 1)
        action()
    }
}

@Composable
fun Chip(text: String, chosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, onPaper: Boolean = true) {
    val face = if (chosen) Desk.ink else if (onPaper) Desk.paperEdge.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.13f)
    val ink = if (chosen) Desk.paper else if (onPaper) Desk.ink else Desk.onMat
    Box(
        modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).background(face)
            .clickable(role = Role.Tab, onClick = onClick).semantics { selected = chosen }
            .padding(horizontal = 14.dp),
        Alignment.Center,
    ) { Text(text, LocalType.current.label, ink, maxLines = 1) }
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val type = LocalType.current
    val focus = LocalFocusManager.current
    Column(modifier) {
        Text(label, type.label, Desk.inkSoft)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value, onChange,
            Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = type.body.copy(color = Desk.ink),
            singleLine = true,
            cursorBrush = SolidColor(Desk.tomato),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                        .drawBehind { drawLine(Desk.ink, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx()) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    Alignment.CenterStart,
                ) { inner() }
            },
        )
    }
}

/** [track] paints the groove, so the colour mixer can show the colours it offers. */
@Composable
fun SlideBar(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    track: Brush = SolidColor(Desk.paperEdge),
) {
    val change by rememberUpdatedState(onChange)
    Row(modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, LocalType.current.label, Desk.ink, Modifier.width(74.dp), maxLines = 1)
        Box(
            Modifier.weight(1f).height(48.dp)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                    setProgress { change(it.coerceIn(0f, 1f)); true }
                }
                .pointerInput(Unit) {
                    val knob = 13.dp.toPx()
                    fun at(x: Float) = ((x - knob) / (size.width - knob * 2)).coerceIn(0f, 1f)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        change(at(down.position.x))
                        drag(down.id) {
                            it.consume()
                            change(at(it.position.x))
                        }
                    }
                }
                .drawBehind {
                    val knob = 13.dp.toPx()
                    val height = 16.dp.toPx()
                    val top = (size.height - height) / 2
                    drawRoundRect(track, Offset(0f, top), Size(size.width, height), CornerRadius(height / 2))
                    drawRoundRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.20f), Color.Transparent), top, top + height * 0.5f), Offset(0f, top), Size(size.width, height), CornerRadius(height / 2))
                    val middle = Offset(knob + (size.width - knob * 2) * value.coerceIn(0f, 1f), size.height / 2)
                    drawCircle(Color.Black.copy(alpha = 0.25f), knob, middle + Offset(0f, 2.dp.toPx()))
                    drawCircle(Color.White, knob, middle)
                    drawCircle(Desk.ink, knob * 0.42f, middle)
                },
        )
    }
}

/** The open sheets, so the back key closes the top one before it leaves the screen. */
class OpenSheets {
    private val closers = mutableStateListOf<() -> Unit>()
    val any: Boolean get() = closers.isNotEmpty()

    fun add(close: () -> Unit) {
        closers += close
    }

    fun remove(close: () -> Unit) {
        closers -= close
    }

    fun closeTop(): Boolean {
        val close = closers.lastOrNull() ?: return false
        close()
        return true
    }
}

val LocalSheets = staticCompositionLocalOf { OpenSheets() }

/** A sheet of paper that slides up from the bottom. */
@Composable
fun PaperSheet(visible: Boolean, title: String, onClose: () -> Unit, scrolls: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val sheets = LocalSheets.current
    val close by rememberUpdatedState(onClose)
    DisposableEffect(visible) {
        val closer = { close() }
        if (visible) sheets.add(closer)
        onDispose { sheets.remove(closer) }
    }
    Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
        AnimatedVisibility(visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.46f))
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = Strings.CLOSE, onClick = onClose),
            )
        }
        AnimatedVisibility(visible, enter = slideInVertically(tween(260)) { it }, exit = slideOutVertically(tween(200)) { it }) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(top = 60.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Desk.paper)
                    // Taps on the paper must not fall through to the dark area that closes the sheet.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .imePadding().windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, LocalType.current.title, Desk.ink, Modifier.weight(1f).semantics { heading() }, maxLines = 2)
                    IconButton(PodIcon.Close, Strings.CLOSE, Desk.ink, onClose)
                }
                Column(
                    (if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun PaperRow(
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: PodIcon? = null,
    checked: Boolean? = null,
    trailing: PodIcon? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
            .clickable(role = if (checked == null) Role.Button else Role.Checkbox, onClick = onClick)
            .semantics { if (checked != null) selected = checked }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, Desk.ink, 22.dp)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, LocalType.current.heading, Desk.ink, maxLines = 1)
            if (detail.isNotEmpty()) Text(detail, LocalType.current.small, Desk.inkSoft, maxLines = 2)
        }
        if (checked != null) {
            Box(
                Modifier.padding(start = 12.dp).size(26.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (checked) Desk.ink else Desk.paperEdge),
                Alignment.Center,
            ) { if (checked) Icon(PodIcon.Check, Desk.paper, 17.dp) }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            Icon(trailing, Desk.inkSoft, 18.dp)
        }
    }
}
