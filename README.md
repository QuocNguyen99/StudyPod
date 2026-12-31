# StudyPod

Máy nghe nhạc vòng xoay kiểu Y2K kèm hẹn giờ học. Bấm "Bắt đầu học" thì máy nghe nhạc mở ra toàn màn hình, nhạc chạy và các app bạn chọn bị khóa cho tới khi hết giờ.

![Bàn học, phiên học, menu và xưởng trang trí](docs/images/screens.png)

![Năm trong các bộ phối có sẵn](docs/images/players.png)

## Tính năng

- **Phiên học 15–180 phút.** Hết giờ nhạc nhỏ dần rồi tắt, app tự mở khóa. Muốn dừng sớm phải chờ 10 giây và có thể đổi ý. App bị tắt giữa chừng thì mở lại vẫn tiếp tục phiên cũ.
- **Khóa app.** iOS dùng Screen Time, Android đưa bạn về máy nghe nhạc khi mở app bị khóa.
- **Vặn giờ học bằng vòng xoay.** Mỗi nấc là 5 phút. Vòng đèn quanh vành cho biết còn bao nhiêu thời gian.
- **Nút giữa như nút thật.** Bấm thì lún xuống rồi nảy lên. Vuốt lên xuống từ nút giữa cũng chọn được từng dòng.
- **Máy pixel.** Bảy bộ vẽ bằng ô vuông lớn như game cũ, có cảnh trên thân máy: phố đêm, đồng cỏ, đáy biển, vũ trụ, vườn đào, đêm mưa.
- **Nhạc từ app khác.** Nghe Spotify, YouTube Music hay app nào cũng được, StudyPod chỉ hẹn giờ và khóa app. Trên Android, vòng xoay điều khiển luôn app đó.
- **Cuống vé.** Mỗi phiên học để lại một cuống vé trên bàn học cho tới hết ngày.
- **4 kiểu máy, 5 chất liệu, 5 màn hình, 17 bộ phối.** Tự pha màu, dán sticker hoặc ảnh của mình, viền, móc khóa, khắc chữ.
- **Máy tự đổi theo mùa** và theo Tết, Trung thu, Halloween, Giáng sinh, cho tới khi bạn chọn bộ khác.
- **Nhạc của bạn.** Nhập MP3, M4A, AAC, FLAC, WAV hoặc file zip, sửa tên và ảnh bìa, tạo playlist.
- **3 âm nền có sẵn** (mưa, sóng biển, ồn trầm) do app tự tạo, không cần bản quyền.

Mọi thứ nằm trong máy, app không gửi dữ liệu đi đâu.

## Cấu trúc

| Thư mục | Nội dung |
|---|---|
| `shared` | Toàn bộ giao diện và xử lý, viết bằng Kotlin và Compose Multiplatform. `iosMain`, `androidMain` là phần riêng của từng máy |
| `iosApp` | App iOS bằng Swift, extension mở khóa (`Monitor`) và màn hình chắn (`Shield`) |
| `androidApp` | App Android |
| `preview` | Chạy giao diện trên máy tính, chỉ dùng khi phát triển |

## Chạy iOS

Cần máy Mac chip Apple, Xcode bản mới nhất (tối thiểu 16) và JDK 17 trở lên.

1. Mở `iosApp/Config/Signing.xcconfig`, điền `DEVELOPMENT_TEAM` và đổi `APP_BUNDLE_ID` thành tên của bạn.
2. Mở `iosApp/StudyPod.xcodeproj`, chọn iPhone thật rồi bấm Run.

Máy ảo vẫn chạy được mọi thứ trừ khóa app, vì Screen Time chỉ có trên iPhone thật.

**Trước khi đưa lên TestFlight hoặc App Store**, bạn phải [xin Apple quyền Family Controls (Distribution)](https://developer.apple.com/contact/request/family-controls-distribution) cho cả ba bundle ID: app, `.monitor` và `.shield`. Nên xin sớm vì phải chờ duyệt.

## Chạy Android

Mở thư mục này bằng Android Studio rồi chạy `androidApp`. Cần Android 9 trở lên.

Lần đầu chọn app để khóa, máy sẽ hỏi quyền xem app đang mở và quyền hiển thị trên app khác. Xiaomi, Oppo, Vivo cần thêm bước tắt tối ưu pin cho StudyPod.

Khi đăng Google Play, bạn phải khai báo lý do dùng `FOREGROUND_SERVICE_SPECIAL_USE` và `PACKAGE_USAGE_STATS`.

## Xem giao diện trên máy tính

```sh
./gradlew :preview:run           # mở app trong cửa sổ
./gradlew :preview:screenshots   # vẽ mọi màn hình ra preview/build/screenshots
./gradlew :shared:jvmTest        # chạy unit test
```

Bản xem trước không phát tiếng và không khóa app nào.

## Giấy phép của phông chữ

VT323 và Be Vietnam Pro dùng giấy phép SIL Open Font License, xem thư mục `licenses`.
