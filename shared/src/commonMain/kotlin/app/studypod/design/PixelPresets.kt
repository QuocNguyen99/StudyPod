package app.studypod.design

/** Players that look like a scene from an old video game. */
val PixelPresets: List<SkinPreset> = listOf(
    SkinPreset(
        "Phố đêm",
        Skin(
            finish = Finish.Pixel, scene = PixelScene.City, body = 0xFF2A2568, bodyEnd = 0xFF6A3E8E, wheel = 0xFF3B3580,
            wheelEnd = 0xFF2C2763, button = 0xFFFFC857, lcd = LcdTheme.PixelNight, charm = "pixelcat",
        ),
    ),
    SkinPreset(
        "Đồng cỏ",
        Skin(
            finish = Finish.Pixel, scene = PixelScene.Meadow, body = 0xFF6CC4F0, bodyEnd = 0xFFBCE8F5, wheel = 0xFFFFF6DC,
            wheelEnd = 0xFFF0DDB0, button = 0xFFF2674A, lcd = LcdTheme.PixelDay, charm = "pixelflower",
        ),
    ),
    SkinPreset(
        "Đáy biển",
        Skin(
            model = PodModel.Pebble, finish = Finish.Pixel, scene = PixelScene.Ocean, body = 0xFF3FB6E0, bodyEnd = 0xFF1A4C93,
            wheel = 0xFFEAF8FF, wheelEnd = 0xFFB5DDF0, button = 0xFFFF9A3D, lcd = LcdTheme.Ice, charm = "pixelfish",
        ),
    ),
    SkinPreset(
        "Vũ trụ",
        Skin(
            model = PodModel.Brick, finish = Finish.Pixel, scene = PixelScene.Space, body = 0xFF1C1440, bodyEnd = 0xFF0B0A22,
            wheel = 0xFFD9D6F2, wheelEnd = 0xFFAAA4D6, button = 0xFFFF5D8F, lcd = LcdTheme.PixelNight, charm = "pixelrocket",
        ),
    ),
    SkinPreset(
        "Vườn đào",
        Skin(
            model = PodModel.Deck, finish = Finish.Pixel, scene = PixelScene.Sakura, body = 0xFFFFE1EA, bodyEnd = 0xFFF7B9D2,
            wheel = 0xFFFFF7FA, wheelEnd = 0xFFF6CFDD, button = 0xFFE0558A, lcd = LcdTheme.PixelPink, charm = "pixelheart",
        ),
    ),
    SkinPreset(
        "Đêm mưa",
        Skin(
            finish = Finish.Pixel, scene = PixelScene.Rain, body = 0xFF4A5D86, bodyEnd = 0xFF2C3557, wheel = 0xFFD8E0EE,
            wheelEnd = 0xFFAAB7D0, button = 0xFFFFC27A, lcd = LcdTheme.PixelNight, charm = "pixelcloud",
        ),
    ),
    SkinPreset(
        "Băng 8-bit",
        Skin(
            model = PodModel.Deck, finish = Finish.Pixel, body = 0xFF7FE0C3, bodyEnd = 0xFF45B79C, wheel = 0xFFFFF6DC,
            wheelEnd = 0xFFEBD9A8, button = 0xFFFF6F61, lcd = LcdTheme.Moss, charm = "pixelstar", engraving = "press start",
            stickers = listOf(sticker("tape", 0.13f, 0.93f, 0.9f), sticker("ghost", 0.88f, 0.93f, 0.8f)),
        ),
    ),
)
