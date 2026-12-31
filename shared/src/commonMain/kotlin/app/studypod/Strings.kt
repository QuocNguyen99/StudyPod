package app.studypod

import app.studypod.core.Ambient
import app.studypod.core.LockPermission
import app.studypod.core.RepeatMode
import app.studypod.core.StudySource
import app.studypod.design.Finish
import app.studypod.design.LcdTheme
import app.studypod.design.PixelScene
import app.studypod.design.PodModel
import app.studypod.design.Trim

/** Every text the user reads, in one place so another language can be added later. */
object Strings {
    const val APP = "StudyPod"

    // Player screen
    const val NOW_PLAYING = "Đang phát"
    const val SONGS = "Bài hát"
    const val PLAYLISTS = "Playlist"
    const val ARTISTS = "Nghệ sĩ"
    const val ALBUMS = "Album"
    const val COVERS = "Kệ đĩa"
    const val SHUFFLE_ALL = "Phát ngẫu nhiên"
    const val SOUNDS = "Âm nền"
    const val SETTINGS = "Cài đặt"
    const val STUDY = "Phiên học"
    const val TIMER = "Vặn giờ học"
    const val TIMER_HINT = "Bấm nút giữa để bắt đầu"
    const val MENU = "MENU"
    const val LIBRARY = "Thư viện"
    const val EMPTY_LIST = "Chưa có gì ở đây"
    const val EMPTY_LIBRARY_HINT = "Bấm $LIBRARY trên thân máy để thêm bài"
    const val NOTHING_PLAYING = "Chưa phát bài nào"
    const val CLICK_SOUND = "Tiếng click"
    const val HAPTICS = "Rung"
    const val ON = "Bật"
    const val OFF = "Tắt"
    const val SHUFFLE = "Trộn bài"
    const val REPEAT = "Lặp lại"
    const val CANNOT_PLAY = "Không phát được bài này"

    const val ADD_TO_PLAYLIST = "Thêm vào playlist"
    const val NO_PLAYLIST_HINT = "Tạo playlist trong $LIBRARY"

    // Spoken by screen readers
    const val WHEEL = "Vòng xoay"
    const val WHEEL_SELECT = "Chọn"
    const val WHEEL_NEXT_ITEM = "Mục tiếp theo"
    const val WHEEL_PREVIOUS_ITEM = "Mục trước đó"
    const val WHEEL_MENU = "Quay lại"
    const val PLAY_PAUSE = "Phát hoặc dừng"
    const val NEXT_SONG = "Bài sau"
    const val PREVIOUS_SONG = "Bài trước"

    // Keys on the body
    const val KEY_DESK = "Bàn học"
    const val KEY_DECORATE = "Trang trí"
    const val KEY_STOP = "Dừng phiên"
    const val KEY_CONTINUE = "Học tiếp"

    // Session
    const val FOCUSING = "Đang học"
    const val FOCUSING_LOCKED = "Đang học, app đã khóa"
    fun stoppingIn(seconds: Int) = "Dừng sau $seconds giây"
    const val STOP_HINT = "Bấm nút giữa để học tiếp"
    fun done(minutes: Int) = "Xong $minutes phút"
    fun stopped(minutes: Int) = "Dừng ở $minutes phút"
    const val DONE_HINT = "Bấm nút giữa để về bàn học"
    const val TIME_LEFT = "Thời gian còn lại"
    fun blockedApp(name: String, minutes: Int) = "$name đang khóa, còn $minutes phút"

    // Desk
    const val DESK_TITLE = "Hôm nay học bao lâu?"
    const val DESK_TITLE_RUNNING = "Đang trong phiên học"
    const val DESK_DECORATE = "Trang trí"
    fun minutes(value: Int) = "$value phút"
    const val MINUTES = "phút"
    const val LESS = "Bớt 5 phút"
    const val MORE = "Thêm 5 phút"
    const val MUSIC_ROW = "Nghe gì"
    const val LOCK_ROW = "Khóa app"
    const val LOCK_NONE = "Chưa chọn app nào"
    fun lockCount(count: Int) = "$count mục sẽ bị khóa"
    const val LOCK_NEEDS_PERMISSION = "Cần cấp quyền trước"
    const val LOCK_UNSUPPORTED = "Máy này không hỗ trợ khóa app"
    const val START = "Bắt đầu học"
    const val JUST_LISTEN = "Chỉ nghe nhạc"
    const val OPEN_POD = "Mở máy"
    const val RETURN_TO_SESSION = "Quay lại phiên học"
    const val ALL_SONGS = "Tất cả bài hát"
    const val OTHER_MUSIC = "Nhạc từ app khác"
    const val OTHER_APP = "App khác"
    const val OTHER_MUSIC_HINT = "StudyPod chỉ hẹn giờ và khóa app, không phát tiếng. App nhạc bạn chọn sẽ không bị khóa."
    const val OTHER_MUSIC_HINT_UNKNOWN = "StudyPod chỉ hẹn giờ và khóa app, không phát tiếng. Nhớ đừng khóa app bạn dùng để nghe."
    fun otherMusic(source: StudySource.OtherApp) = source.name.ifBlank { OTHER_MUSIC }
    const val OPEN_MUSIC = "Mở nhạc"
    fun songCount(count: Int) = "$count bài"

    // Stubs of finished sessions
    const val STUBS_TODAY = "Cuống vé hôm nay"
    const val STUB_DONE = "XONG"
    fun stubsSpoken(count: Int, minutes: Int) = "Hôm nay $count phiên học, $minutes phút"

    // Lock sheet
    const val LOCK_TITLE = "Chọn app cần khóa"
    const val LOCK_INTRO = "Khi đang học, mở các app này sẽ bị chặn. Hết giờ thì tự mở lại."
    const val LOCK_PICK_SYSTEM = "Chọn app trong danh sách của iPhone"
    const val LOCK_SEARCH = "Tìm app"
    const val LOCK_PERMISSION_TITLE = "Cần cấp quyền"
    const val GRANT = "Cấp quyền"
    fun permissionTitle(permission: LockPermission) = when (permission) {
        LockPermission.ScreenTime -> "Thời gian sử dụng"
        LockPermission.UsageAccess -> "Quyền xem app đang mở"
        LockPermission.DrawOverApps -> "Hiển thị trên app khác"
        LockPermission.Notifications -> "Thông báo"
    }

    fun permissionReason(permission: LockPermission) = when (permission) {
        LockPermission.ScreenTime -> "Để iPhone cho phép StudyPod khóa app khi bạn học."
        LockPermission.UsageAccess -> "Để biết khi nào bạn mở một app đang bị khóa."
        LockPermission.DrawOverApps -> "Để đưa bạn về máy nghe nhạc khi app đó mở ra."
        LockPermission.Notifications -> "Để hiện thời gian còn lại khi tắt màn hình."
    }
    const val BATTERY_HINT =
        "Máy Xiaomi, Oppo, Vivo hay tự tắt app chạy nền. Nếu khóa không hoạt động, hãy tắt tối ưu pin và cho StudyPod mở cửa sổ khi chạy nền trong cài đặt máy."

    // Library
    const val ADD_MUSIC = "Thêm nhạc"
    const val ADD_MUSIC_HINT = "Nhận MP3, M4A, AAC, FLAC, WAV và file zip."
    fun importing(done: Int, total: Int) = "Đang thêm ${done + 1}/$total"
    fun importDone(added: Int) = "Đã thêm $added bài"
    fun importSkipped(names: List<String>) =
        "Không đọc được ${names.size} file: " + names.take(3).joinToString() + if (names.size > 3) "…" else ""
    const val NEW_PLAYLIST = "Tạo playlist"
    const val PLAYLIST_NAME = "Tên playlist"
    const val EMPTY_LIBRARY = "Thư viện đang trống"
    const val EMPTY_LIBRARY_BODY = "Thêm file nhạc có sẵn trong máy, hoặc nghe âm nền mưa, sóng biển mà không cần thêm gì."
    const val EMPTY_PLAYLISTS = "Chưa có playlist nào"
    const val EDIT_SONG = "Sửa bài hát"
    const val SONG_TITLE = "Tên bài"
    const val SONG_ARTIST = "Nghệ sĩ"
    const val SONG_ALBUM = "Album"
    const val CHANGE_COVER = "Đổi ảnh bìa"
    const val REMOVE_COVER = "Bỏ ảnh bìa"
    const val DELETE_SONG = "Xóa bài hát"
    const val DELETE_SONG_CONFIRM = "Bấm lần nữa để xóa hẳn"
    const val DELETE_PLAYLIST = "Xóa playlist"
    const val IN_PLAYLISTS = "Thuộc playlist"
    const val SONGS_IN_PLAYLIST = "Bài trong playlist"
    const val MOVE_UP = "Chuyển lên"
    const val SAVE_FAILED = "Không lưu được. Máy có thể đã hết bộ nhớ."
    const val SAVE = "Lưu"
    const val CLOSE = "Đóng"
    const val BACK = "Quay lại"
    const val UNKNOWN_ARTIST = "Chưa rõ nghệ sĩ"

    // Workshop
    const val WORKSHOP = "Xưởng trang trí"
    const val DONE = "Xong"
    const val UNDO_PRESET = "Lấy lại thiết kế cũ"
    const val TAB_PRESETS = "Bộ phối"
    const val TAB_BODY = "Máy"
    const val TAB_COLORS = "Màu"
    const val TAB_SCREEN = "Màn hình"
    const val TAB_STICKERS = "Sticker"
    const val TAB_TRIM = "Viền"
    const val TAB_CHARM = "Móc khóa"
    const val FOLLOW_SEASON = "Tự đổi theo mùa"
    const val TAB_ENGRAVING = "Khắc chữ"
    const val BODY_SHAPE = "Kiểu máy"
    const val BODY_FINISH = "Chất liệu"
    const val PIXEL_SCENE = "Cảnh pixel"
    const val PART_BODY = "Thân trên"
    const val PART_BODY_END = "Thân dưới"
    const val PART_WHEEL = "Vòng xoay"
    const val PART_WHEEL_END = "Viền vòng"
    const val PART_BUTTON = "Nút giữa"
    const val TRIM_COLOR = "Màu viền"
    const val MIX_COLOR = "Tự pha màu"
    const val HUE = "Sắc màu"
    const val SATURATION = "Độ đậm"
    const val BRIGHTNESS = "Độ sáng"
    const val STICKER_HINT = "Chạm để dán. Trên máy: kéo để di chuyển, chụm hai ngón để xoay và phóng to."
    const val STICKER_PHOTO = "Ảnh của bạn"
    const val STICKER_SIZE = "Cỡ"
    const val STICKER_TURN = "Xoay"
    const val STICKER_FRONT = "Lên trên"
    const val STICKER_DELETE = "Gỡ"
    const val NO_CHARM = "Không treo"
    const val ENGRAVING_LABEL = "Chữ khắc trên thân máy"
    const val ENGRAVING_LIMIT = 24

    fun ambient(ambient: Ambient) = when (ambient) {
        Ambient.Rain -> "Mưa"
        Ambient.Waves -> "Sóng biển"
        Ambient.Brown -> "Ồn trầm"
    }

    fun repeat(mode: RepeatMode) = when (mode) {
        RepeatMode.Off -> OFF
        RepeatMode.All -> "Tất cả"
        RepeatMode.One -> "Một bài"
    }

    fun model(model: PodModel) = when (model) {
        PodModel.Classic -> "Cổ điển"
        PodModel.Pebble -> "Viên sỏi"
        PodModel.Brick -> "Cục gạch"
        PodModel.Deck -> "Đầu băng"
    }

    fun finish(finish: Finish) = when (finish) {
        Finish.Glossy -> "Nhựa bóng"
        Finish.Brushed -> "Nhôm xước"
        Finish.Clear -> "Trong suốt"
        Finish.Glitter -> "Kim tuyến"
        Finish.Matte -> "Nhám"
        Finish.Pixel -> "Pixel"
    }

    fun scene(scene: PixelScene) = when (scene) {
        PixelScene.Plain -> "Trơn"
        PixelScene.City -> "Phố đêm"
        PixelScene.Meadow -> "Đồng cỏ"
        PixelScene.Ocean -> "Đáy biển"
        PixelScene.Space -> "Vũ trụ"
        PixelScene.Sakura -> "Vườn đào"
        PixelScene.Rain -> "Đêm mưa"
    }

    fun lcd(theme: LcdTheme) = when (theme) {
        LcdTheme.Day -> "Ban ngày"
        LcdTheme.Night -> "Ban đêm"
        LcdTheme.Moss -> "Xanh rêu"
        LcdTheme.Ice -> "Xanh băng"
        LcdTheme.Candy -> "Kẹo hồng"
        LcdTheme.PixelDay -> "Pixel sáng"
        LcdTheme.PixelNight -> "Pixel đêm"
        LcdTheme.PixelPink -> "Pixel hồng"
    }

    fun trim(trim: Trim) = when (trim) {
        Trim.None -> "Không viền"
        Trim.Pearls -> "Ngọc trai"
        Trim.Gems -> "Đá lấp lánh"
        Trim.Lace -> "Ren"
        Trim.Hearts -> "Trái tim"
        Trim.Stitch -> "Đường chỉ"
    }
}

fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 500) / 1000
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    val rest = (seconds % 60).toString().padStart(2, '0')
    return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$rest" else "$minutes:$rest"
}
