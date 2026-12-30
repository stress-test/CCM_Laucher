# Kiến trúc và kiểm thử

| Thành phần | Trách nhiệm |
| --- | --- |
| `core/src/lib.rs` | Danh mục phiên bản, Java, mã băm, RAM, FPS, độ phân giải, trình kết xuất, thứ tự khởi chạy và cập nhật options.txt |
| `core/src/valley.rs` | Vẽ phong cảnh 320 × 160 một lần khi mở màn hình |
| `app/src/main/java/vn/lamine/mobile/Core.java` | JNI và dữ liệu thiết bị |
| `Home.java`, `Login.java` | Giao diện Android tiếng Việt và đăng nhập qua luồng Microsoft của Amethyst |
| `Engine.java` | Kiểm tra SHA-256 và cài Java, tạo cấu hình, tách thư mục thế giới |
| `patches/amethyst-1.1.7.patch` | Điều chỉnh bộ chạy, loại nhật ký xác thực và hạn chế bộ nhớ Java ban đầu |
| `versions.json` | Mã phiên bản và địa chỉ metadata từ Mojang, không chứa game |

Tiến trình launcher xử lý tài khoản, bộ nhớ, Java và tệp cần tải. Khi đã sẵn sàng, Android mở MainActivity trong tiến trình game riêng. Backend chuẩn bị LWJGL, đồ họa, âm thanh, điều khiển cảm ứng và JVM. Dữ liệu phiên Microsoft được lưu trong vùng riêng của ứng dụng. Tính năng sao lưu Android của ứng dụng được tắt. Hãy đăng xuất trước khi bàn giao thiết bị.

## Kiểm thử tự động

```bash
cargo test --manifest-path core/Cargo.toml --locked
cargo fmt --manifest-path core/Cargo.toml -- --check
./build.sh x86_64 debug
```

## Chạy thử JVM trên máy ảo

Dùng máy ảo thử nghiệm mới. Cài APK debug, chọn 1.16.5 và bấm **Tải trước Java**. Sau khi hoàn tất, chạy các lệnh dưới đây. Bài kiểm tra dùng cấu hình hiện tại và thực thi lớp Probe do dự án tự biên dịch, không cần tài khoản hay tệp game.

```bash
adb shell am start -W -n vn.lamine.mobile/.ProbeActivity
adb shell run-as vn.lamine.mobile cat cache/test.txt
```

JVM khởi động bất đồng bộ. Nếu tệp chưa xuất hiện, chờ thêm rồi đọc lại. Dòng đầu trả về phiên bản Java. Lớp kiểm tra nằm riêng trong source set debug. Bản release không có Activity này.

## Trước khi công bố bản ổn định

- Kiểm tra đăng nhập, đăng xuất và làm mới phiên bằng tài khoản được cấp quyền.
- Xác nhận tải lại sau khi gián đoạn, kiểm tra tệp lỗi và dung lượng trống.
- Chạy từng nhóm Java trên điện thoại ARM64, kiểm tra hiển thị, tiếng, điều khiển, lưu và mở lại thế giới.
- Đo FPS và bộ nhớ theo GPU, bản game và chế độ. Kiểm tra thêm trên thiết bị dùng trang nhớ 16 KB.
