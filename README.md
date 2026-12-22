# AnhYTB — Trình Phát YouTube Android Không Quảng Cáo (Chuẩn Vanced)

**AnhYTB** là ứng dụng YouTube Android Native (Kotlin + Jetpack Compose + Media3 ExoPlayer + NewPipeExtractor) thiết kế theo phong cách **AMOLED Đen Tuyền chuẩn YouTube Vanced**, không cần MicroG/GmsCore (siêu tiết kiệm pin, 0% dịch vụ chạy ngầm khi nghỉ) và tối ưu chuyên sâu cho **nghe Audio tắt màn hình**, **tai nghe Bluetooth 1 nút**, **Remote chụp ảnh Bluetooth** và **tiết kiệm 4G**.

## Tải APK Cài Đặt Ngay (v2.8.0 — Android 8.0+)

> **[TẢI NGAY AnhYTB-v2.8.0.apk (16.5 MB)](https://github.com/quocanhduongvn/AnhYTB/raw/main/releases/AnhYTB-v2.8.0.apk)**

*(Từ bản v2.8.0 trở đi, ứng dụng hỗ trợ **tự kiểm tra và cập nhật 1 chạm ngay bên trong app** mà không cần tải thủ công!)*

### Hướng dẫn cài nhanh trên Android / Xiaomi (MIUI & HyperOS)
1. Bấm link tải ở trên về điện thoại và chạm vào file **`AnhYTB-v2.8.0.apk`** để cài đặt.
2. Nếu Google Play Protect hiện cảnh báo: bấm **Chi tiết khác (More details)** → **Vẫn cài đặt (Install anyway)**.
3. *(Riêng Xiaomi)* Để chạy tắt màn hình không bị hệ thống ngắt nền: nhấn giữ icon **AnhYTB** → **Thông tin ứng dụng** → **Pin (Battery saver)** → chọn **Không hạn chế (No restrictions)**.
4. Mở app lần đầu, bấm **Cho phép Thông báo** để thanh điều khiển màn hình khóa hoạt động đầy đủ.

---

## Tính Năng Đặc Biệt

### 1. Chặn 100% Quảng Cáo & SponsorBlock Tự Động
- **0% quảng cáo YouTube & 0% quảng cáo banner:** Trích xuất trực tiếp luồng phát sạch.
- **SponsorBlock tích hợp (`sponsor.ajay.app`):** Tự động nhảy qua đoạn YouTuber tự đọc quảng cáo tài trợ, tự quảng bá, nhắc đăng ký và intro dài; hiển thị vạch xanh lá/vàng trực quan trên thanh tiến trình giống YouTube ReVanced.

### 2. Tối Ưu Đặc Biệt Cho Tai Nghe Bluetooth 1 Nút & Remote Khi Tắt Màn Hình
- **Chế độ "1 bấm = Tua tiến +20s" cho tai nghe Bluetooth 1 nút:** Khắc phục triệt để lỗi tai nghe 1 nút tự gọi lại số (Redial) khi bấm đúp — chỉ cần bấm 1 lần lúc tắt màn hình là tua ngay `+20s` (có tiếng "tít" nhẹ báo nhận lệnh).
- **Hỗ trợ chế độ Đa bấm (Multi-Tap):** 1 bấm = Phát/Dừng · 2 bấm = Tua tiến `+Xs` · 3 bấm = Tua lùi `-Xs`.
- **Bước tua linh hoạt (`5s` – `120s`, mặc định `20s`):** Tăng/giảm nhanh ngay dưới trình phát hoặc trong tab Tai nghe.
- **Hỗ trợ Remote Bluetooth (TikTok / Chụp ảnh):**
  - **Khi mở màn hình:** Nút tăng/giảm âm lượng hoạt động bình thường 100%.
  - **Khi tắt màn hình / khóa máy:** Bấm 1 lần nút Chụp ảnh (`VOL+`) trên Remote → **Tua tiến `+20s`**, `VOL-` → **Tua lùi `-20s`** (tự giữ nguyên mức âm lượng, tương thích cả khi Remote đánh thức màn hình khóa trên Xiaomi MIUI/HyperOS).
- **Màn hình khóa chuẩn đối xứng:** 3 nút cân đối rõ hướng **`[ ◀◀ Tua lùi ] — [ ▶ / ❚❚ ] — [ ▶▶ Tua tiến ]`**.
- **Công cụ kiểm tra mã phím Bluetooth Realtime:** Xem trực tiếp mã phím tai nghe/remote gửi về.

### 3. Nghe Audio Siêu Tốc, Tiết Kiệm 4G & Tải Offline (0% Mạng)
- **Mặc định chế độ Nghe Audio siêu tốc:** Mở phát sau ~0.5 giây, chuyển sang **Xem Video (lên đến 1080p)** chỉ bằng **1 chạm** mà không mất giây đang nghe.
- **Tự động tải trước thông minh theo mạng:**
  - **Wi-Fi:** Tải trước sâu **5–10 phút** + giữ sẵn **2 phút** tua lùi + nạp trước video kế tiếp.
  - **4G/5G (Tiết kiệm 4G):** Tự giảm đệm trước xuống **2.5 phút (~2 MB)** để tránh phí data khi đổi bài, kèm công tắc **Audio siêu tiết kiệm 4G (~56 kbps, nghe 1 tiếng chỉ tốn ~25 MB)**.
- **Disk Cache thông minh 300 MB (`SimpleCache`):** Chống rớt mạng khi đi thang máy/sóng yếu, tự dọn file cũ khi đầy.
- **Tải Audio / Video về máy nghe Offline:** Tải luồng Audio (~1 MB/phút) hoặc Video MP4 khi có Wi-Fi → ra ngoài tắt 4G/bật chế độ máy bay vẫn phát mượt, vẫn tua `+20s` bằng tai nghe & nhớ vị trí.

### 4. Giao Diện Vanced AMOLED & Cử Chỉ Chuyên Nghiệp
- **AMOLED Pure Black (`#000000`):** Đầy đủ Phát Nền, **Cửa sổ bật lên (PiP thật của Android)**, Bình luận thật, Đăng ký kênh cục bộ, Danh sách phát, Lịch sử xem.
- **Nhấn giữ trên khung video/audio → Phát nhanh `3x`:** Rung nhẹ & hiện huy hiệu `▶▶ Tốc độ 3x`, nhả tay lập tức trả về tốc độ cũ (giống Facebook / YouTube).
- **Cử chỉ vuốt chuẩn UC Browser khi Toàn màn hình (Fullscreen):**
  - Vuốt ngang Trái/Phải → Tua thời gian mượt mà (hiện thời gian đích & độ lệch).
  - Vuốt dọc nửa **Trái** → Chỉnh **Độ sáng màn hình**.
  - Vuốt dọc nửa **Phải** → Chỉnh **Âm lượng**.
- **Chạm đúp nửa trái/phải video:** Tua nhanh `-20s` / `+20s`.
- **Phụ đề (CC / Subtitles):** Bật/tắt & chọn ngôn ngữ phụ đề (ưu tiên Tiếng Việt / Tiếng Anh) ngay trên khung video.

### 5. Tiện Ích Nghe Audio Thông Minh
- **Tự động nhớ vị trí đã xem/nghe (200 video):** Lưu định kỳ mỗi 5 giây và ngay khi tua/dừng/thoát app; mở lại tự phát tiếp (lùi nhẹ 2 giây cho liền câu nói) + hiển thị vệt đỏ tiến độ dưới mọi thumbnail.
- **Hẹn giờ tắt ngủ (Sleep Timer):** `10p / 15p / 30p / 45p / 60p / 90p / Hết video hiện tại` kèm giảm dần âm lượng êm dịu (**Fade-out 10 giây cuối**).
- **Tăng âm lượng giọng nói (`Volume Boost +0% → +100%`)** bằng `LoudnessEnhancer` & **Bỏ qua khoảng lặng (`Skip Silence`)**.
- **Hàng đợi phát (`Queue`) + Tự động chuyển bài (`Auto-Play` cả khi tắt màn hình) + Lặp lại 1 bài (`Repeat One`)**.
- **Không cần MicroG / Không cần đăng nhập Google:** 0% dịch vụ chạy ngầm khi nghỉ, siêu nhẹ pin.

---

## Công Nghệ Sử Dụng
- **Ngôn ngữ & UI:** Kotlin 2.0, Jetpack Compose (Material 3 AMOLED)
- **Media Engine:** AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `SimpleCache`, `LoudnessEnhancer`, `DefaultLoadControl`)
- **YouTube Extractor:** [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) + OkHttp
- **SponsorBlock:** [SponsorBlock Public API](https://sponsor.ajay.app)
- **Lưu trữ cục bộ:** Jetpack DataStore Preferences + Kotlinx Serialization

---

## Cách Build Từ Mã Nguồn (Windows)

```powershell
# 1. Cài tự động JDK 17 + Android SDK Command-Line Tools (nếu máy chưa có)
.\scripts\setup-android-env.ps1

# 2. Chạy toàn bộ Unit Test và đóng gói file APK Release
.\build-apk.ps1
```
