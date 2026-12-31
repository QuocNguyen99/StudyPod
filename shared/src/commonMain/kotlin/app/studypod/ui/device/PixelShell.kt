package app.studypod.ui.device

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import app.studypod.design.PixelScene
import app.studypod.design.PodModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** The body of a pixel player. Its two colours are the sky, the water or whatever the scene stands in. */
internal fun DrawScope.pixelShell(look: ShellLook) {
    val w = size.width.toInt()
    val h = size.height.toInt()
    dithered(w, h, look.top, look.bottom)
    when (look.scene) {
        PixelScene.Plain -> Unit
        PixelScene.City -> city(w, h, look)
        PixelScene.Meadow -> meadow(w, h)
        PixelScene.Ocean -> ocean(w, h, look)
        PixelScene.Space -> space(w, h, look)
        PixelScene.Sakura -> sakura(w, h)
        PixelScene.Rain -> rain(w, h, look)
    }
    if (look.model == PodModel.Brick) {
        listOf(3, w - 7).forEach { x ->
            disc(x + 2, h - 5, 2, lerp(look.bottom, Color.White, 0.6f))
            block(x + 1, h - 6, 2, 2, lerp(look.bottom, Color.Black, 0.6f))
        }
    }
    block(0, 0, 1, h, Color.White.copy(alpha = 0.35f))
    block(w - 1, 0, 1, h, Color.Black.copy(alpha = 0.28f))
    block(0, h - 1, w, 1, Color.Black.copy(alpha = 0.28f))
}

private fun DrawScope.dithered(w: Int, h: Int, top: Color, bottom: Color) {
    val tones = List(6) { lerp(top, bottom, it / 5f) }
    for (y in 0 until h) {
        val at = y.toFloat() / h * (tones.size - 1)
        val tone = at.toInt()
        block(0, y, w, 1, tones[tone])
        // Wide calm bands with a short mixed stretch between them.
        val mix = ((at - tone) - 0.6f) / 0.4f
        if (mix > 0) for (x in 0 until w) if (threshold(x, y) < mix) block(x, y, 1, 1, tones[tone + 1])
    }
}

private fun DrawScope.stars(w: Int, h: Int, count: Int, random: Random) = repeat(count) {
    val x = 2 + random.nextInt(w - 4)
    val y = 2 + random.nextInt(h - 4)
    val color = Color.White.copy(alpha = 0.45f + random.nextFloat() * 0.5f)
    block(x, y, 1, 1, color)
    if (it % 9 == 0) {
        val soft = color.copy(alpha = color.alpha * 0.5f)
        block(x - 1, y, 1, 1, soft); block(x + 1, y, 1, 1, soft); block(x, y - 1, 1, 1, soft); block(x, y + 1, 1, 1, soft)
    }
}

private fun DrawScope.city(w: Int, h: Int, look: ShellLook) {
    val random = Random(8)
    stars(w, h * 7 / 10, 70, random)
    val moon = h * 55 / 100
    disc(9, moon, 6, Color(0xFFFFF1B8))
    disc(12, moon - 2, 5, lerp(look.top, look.bottom, 0.5f))
    houses(w, h, h * 34 / 100, lerp(look.bottom, Color(0xFF6A5FB0), 0.45f), Color(0xFFFFB86B), 0.18f, random)
    houses(w, h, h * 22 / 100, lerp(look.bottom, Color.Black, 0.55f), Color(0xFFFFE07A), 0.42f, random)
}

/** A row of towers, taller at the sides because the wheel covers the middle. */
private fun DrawScope.houses(w: Int, h: Int, tallest: Int, wall: Color, light: Color, lit: Float, random: Random) {
    var x = -2
    while (x < w) {
        val wide = 7 + random.nextInt(4) * 2
        val side = abs(x + wide / 2 - w / 2) / (w / 2f)
        val top = h - (tallest * (0.45f + 0.35f * side + 0.2f * random.nextFloat())).toInt()
        block(x, top, wide, h - top, wall)
        block(x, top, wide, 1, lerp(wall, Color.White, 0.22f))
        if (random.nextInt(3) == 0) block(x + wide / 2, top - 4, 1, 4, wall)
        for (row in top + 3 until h - 2 step 4) for (column in x + 2 until x + wide - 1 step 3) {
            if (random.nextFloat() < lit) block(column, row, 1, 2, light)
        }
        x += wide + random.nextInt(2)
    }
}

private val cloud = listOf("....wwww......", "..wwwwwwww....", ".wwwwwwwwwwww.", "wwwwwwwwwwwwww", ".ssssssssssss.")

/** Height of a hill line at [x], made of two waves so it does not look regular. */
private fun hill(x: Int, w: Int, base: Int, high: Int, shift: Float): Int {
    val at = x.toFloat() / w * 2 * PI.toFloat()
    return base - (high * (0.5f + 0.35f * sin(at + shift) + 0.15f * sin(at * 2.3f + shift * 3))).toInt()
}

private fun DrawScope.meadow(w: Int, h: Int) {
    val random = Random(4)
    val white = mapOf('w' to Color(0xFFFFFFFF), 's' to Color(0xFFD3ECF7))
    disc(w - 9, h * 54 / 100, 6, Color(0xFFFFDF6B))
    disc(w - 9, h * 54 / 100, 4, Color(0xFFFFF0A8))
    listOf(-4 to 2, w / 2 to 5, 2 to 52, w - 26 to 47, w - 11 to 64).forEach { (x, y) -> sprite(cloud, x, h * y / 100, white) }
    listOf(
        Triple(hillTones(0xFF9BD67B), 24, 1.2f), Triple(hillTones(0xFF6DBB5B), 17, 3.4f), Triple(hillTones(0xFF459A4B), 9, 5.1f),
    ).forEach { (tones, share, shift) ->
        for (x in 0 until w) {
            val top = hill(x, w, h - h * (share - 6).coerceAtLeast(3) / 100, h * 8 / 100, shift)
            block(x, top, 1, h - top, tones.first)
            block(x, top, 1, 1, tones.second)
            for (y in top + 1 until top + 4) if (threshold(x, y) < 0.35f) block(x, y, 1, 1, tones.second)
        }
    }
    val petals = listOf(Color(0xFFFFFFFF), Color(0xFFFFD45E), Color(0xFFFF8FB3))
    repeat(26) {
        val x = 2 + random.nextInt(w - 4)
        val y = h - 3 - random.nextInt(h * 10 / 100)
        val petal = petals[it % petals.size]
        block(x - 1, y, 3, 1, petal); block(x, y - 1, 1, 3, petal); block(x, y, 1, 1, Color(0xFFE08A1E))
    }
}

private fun hillTones(color: Long) = Color(color).let { it to lerp(it, Color.White, 0.3f) }

private val fish = listOf("t..ooo..", "ttoloooo", "ttolooko", "t..ooo..")

private fun DrawScope.ocean(w: Int, h: Int, look: ShellLook) {
    val random = Random(6)
    // Light falling in from above, weaker with depth.
    for (y in 0 until h * 6 / 10) for (x in 0 until w) {
        val ray = (x + y / 3).mod(26)
        if (ray < 7 && threshold(x, y) < 0.34f * (1 - y / (h * 0.6f))) block(x, y, 1, 1, lerp(look.top, Color.White, 0.55f))
    }
    val sand = h - h * 5 / 100
    for (x in 0 until w) {
        val top = hill(x, w, sand + 2, 5, 2f)
        block(x, top, 1, h - top, Color(0xFFE8CF95))
        for (y in top + 1 until h) if (threshold(x, y) < 0.2f) block(x, y, 1, 1, Color(0xFFC9A766))
    }
    val weed = listOf(Color(0xFF1F9D7A), Color(0xFF157A66), Color(0xFFE8638C))
    listOf(2, 7, 12, 17, w - 18, w - 13, w - 8, w - 4).forEachIndexed { index, x ->
        val tall = h * (8 + random.nextInt(9)) / 100
        repeat(tall) { up ->
            val sway = if ((up / 4 + index) % 2 == 0) 0 else 1
            block(x + sway, sand - up + 2, 2, 1, weed[index % 3])
            if (up % 5 == 3) block(x + sway + if (index % 2 == 0) 2 else -1, sand - up + 2, 1, 1, weed[index % 3])
        }
    }
    repeat(24) {
        val x = 3 + random.nextInt(w - 6)
        val y = random.nextInt(h * 9 / 10)
        val color = Color.White.copy(alpha = 0.55f)
        if (it % 3 == 0) { block(x, y - 1, 2, 1, color); block(x, y + 2, 2, 1, color); block(x - 1, y, 1, 2, color); block(x + 2, y, 1, 2, color) } else block(x, y, 1, 1, color)
    }
    fun swim(x: Int, y: Int, body: Long, stripe: Long, left: Boolean) =
        sprite(fish, x, h * y / 100, mapOf('o' to Color(body), 't' to Color(stripe), 'l' to Color(stripe), 'k' to Color(0xFF1B2233)), left)
    swim(4, 53, 0xFFFF9A3D, 0xFFFFF1DC, false)
    swim(w - 13, 58, 0xFFFFD84A, 0xFF3D6BD6, true)
    swim(3, 87, 0xFFFF7FA8, 0xFFFFE3EC, false)
    swim(w - 14, 4, 0xFFFF9A3D, 0xFFFFF1DC, true)
}

private fun DrawScope.space(w: Int, h: Int, look: ShellLook) {
    val haze = lerp(look.top, Color(0xFFFF6FB5), 0.45f)
    fun cloud(cx: Int, cy: Int, r: Int, color: Color) {
        for (y in cy - r until cy + r) for (x in cx - r until cx + r) {
            val far = hypot((x - cx).toFloat(), (y - cy) * 1.4f) / r
            if (threshold(x, y) < 0.55f * (1 - far)) block(x, y, 1, 1, color)
        }
    }
    cloud(w * 9 / 10, h / 2, 34, haze)
    cloud(w / 10, h * 9 / 10, 38, lerp(look.top, Color(0xFF58C7FF), 0.45f))
    stars(w, h, 120, Random(12))
    fun planet(x: Int, y: Int, r: Int, color: Color) = shadedDisc(x, y, r) { across, down, limit ->
        val shade = across + down + (limit - 0.5f) * 0.5f
        val band = ((down + 1) * r).toInt() % 5 == 0
        val base = if (band) lerp(color, Color.White, 0.25f) else color
        when { shade > 0.55f -> lerp(base, Color.Black, 0.45f); shade < -0.75f -> lerp(base, Color.White, 0.4f); else -> base }
    }
    planet(11, h * 92 / 100, 8, Color(0xFFFF9A5C))
    val ring = Color(0xFFFFE3A8)
    for (x in -13..13) {
        val y = h * 92 / 100 - x / 4
        // The far side of the ring is hidden behind the planet.
        if (x < -7 || x > 6) block(11 + x, y, 1, 1, ring)
        block(11 + x, y + 2, 1, 1, lerp(ring, Color(0xFF8A5A3A), 0.35f))
    }
    planet(w - 8, h * 80 / 100, 5, Color(0xFF6FD3C7))
    planet(w - 8, h * 95 / 100, 3, Color(0xFFB79BFF))
}

private fun DrawScope.sakura(w: Int, h: Int) {
    val random = Random(21)
    val far = Color(0xFFB9A3DB)
    val peak = w * 8 / 10
    for (x in 0 until w) {
        val top = h * 80 / 100 + abs(x - peak) * 2 / 3
        block(x, top, 1, h - top, far)
        val snow = 7 - abs(x - peak) / 3 + (x * 7).mod(3)
        if (snow > 0) block(x, top, 1, snow, Color(0xFFFFF6FA))
    }
    for (x in 0 until w) {
        val top = hill(x, w, h - 2, h * 5 / 100, 0.6f)
        block(x, top, 1, h - top, Color(0xFF7DB86A))
        block(x, top, 1, 1, Color(0xFFA7D88C))
    }
    val bark = Color(0xFF6B4038)
    // The trunk follows the left edge, where the wheel leaves room.
    for (y in h * 56 / 100 until h - 3) {
        val lean = ((y - h * 56 / 100) / 14).mod(2)
        block(2 + lean, y, 4, 1, bark)
        block(2 + lean, y, 1, 1, lerp(bark, Color.White, 0.25f))
    }
    val tones = listOf(Color(0xFFF27FA6), Color(0xFFFFA9C6), Color(0xFFFFD2E1))
    tones.forEachIndexed { layer, tone ->
        val r = 9 - layer * 2
        listOf(4 to 56, 14 to 53, 0 to 64, 9 to 60, w - 3 to 3, w - 12 to 1, 3 to 2).forEach { (x, y) -> disc(x - layer, h * y / 100 - layer * 2, r, tone) }
    }
    repeat(46) {
        val x = random.nextInt(w - 2)
        val y = h / 100 * 4 + random.nextInt(h * 92 / 100)
        block(x, y, 2, 1, tones[it % 3])
        if (it % 2 == 0) block(x + 1, y + 1, 1, 1, tones[(it + 1) % 3])
    }
}

private fun DrawScope.rain(w: Int, h: Int, look: ShellLook) {
    val random = Random(31)
    houses(w, h, h * 30 / 100, lerp(look.bottom, Color(0xFF8FA5C9), 0.25f), Color(0xFFFFC27A), 0.12f, random)
    val roof = Color(0xFF2B2740)
    val wall = Color(0xFF453C5E)
    listOf(-3 to 15, w - 17 to 13).forEach { (x, tall) ->
        val top = h - h * tall / 100
        block(x + 2, top, 16, h - top, wall)
        repeat(6) { block(x + 5 - it, top - 6 + it, 10 + it * 2, 1, roof) }
        // One warm window where someone is still studying.
        block(x + 6, top + 4, 8, 7, Color(0xFFFFD27A))
        block(x + 6, top + 4, 8, 1, Color(0xFFFFEDB8))
        block(x + 9, top + 4, 1, 7, roof)
        block(x + 6, top + 7, 8, 1, roof)
    }
    block(0, h - 3, w, 3, lerp(look.bottom, Color.Black, 0.4f))
    repeat(w * h / 95) {
        val x = random.nextInt(w)
        val y = random.nextInt(h)
        val drop = Color(0xFFD5E6FF).copy(alpha = 0.25f + random.nextFloat() * 0.35f)
        repeat(3 + random.nextInt(3)) { step -> block(x - step / 2, y + step, 1, 1, drop) }
    }
}
