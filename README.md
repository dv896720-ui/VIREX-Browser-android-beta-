# VIREX Browser (`com.virex.browser`)

Trình duyệt Android viết bằng Kotlin + Android WebView gốc (XML layout, ViewBinding).

## Tính năng
- Đa tab, lưới tab có ảnh xem trước, đóng tab sẽ `destroy()` WebView để giải phóng RAM
- Thanh điều hướng dưới đáy: Back, Forward, Home, số tab, Menu
- Omnibox thông minh (http/https, tên miền, localhost/IP, hoặc tìm Google) + ProgressBar mảnh
- Sáng/Tối theo hệ thống, có nút chuyển thủ công trong Menu
- Tải xuống bằng DownloadManager hệ thống, video toàn màn hình (`onShowCustomView`)
- Khôi phục tab sau khi mở lại app, mở liên kết từ app khác, upload tệp

## Build tự động bằng GitHub Actions
1. Tạo repo trên GitHub, đẩy toàn bộ thư mục này lên nhánh `main`
2. Vào tab **Actions** → workflow **Build APK** (chạy tự động khi push, hoặc bấm *Run workflow*)
3. Khi xong, mở lần chạy đó → mục **Artifacts** → tải `VIREX-Browser` (chứa `VIREX-Browser.apk`)

Workflow tự tạo Gradle Wrapper nếu repo chưa có. Muốn xuất bản release ký bằng debug keystore,
đổi lệnh thành `./gradlew assembleRelease` (xem chú thích trong `.github/workflows/build-apk.yml`).

## Build trên máy
```bash
gradle wrapper --gradle-version 8.9     # chỉ cần chạy 1 lần, hoặc mở bằng Android Studio
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
Cần JDK 17 và Android SDK 34.
