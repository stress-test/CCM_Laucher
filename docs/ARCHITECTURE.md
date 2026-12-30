# Kiến trúc và kiểm thử

| Thành phần | Trách nhiệm |
| --- | --- |
| `core/src/lib.rs` | Danh mục phiên bản, Java, mã băm, RAM, FPS, độ phân giải, trình kết xuất, thứ tự khởi chạy và cập nhật options.txt |
| `core/src/valley.rs` | Vẽ phong cảnh 320 × 160 một lần khi mở màn hình |
| `app/src/main/java/vn/lamine/mobile/Core.java` | JNI và dữ liệu thiết bị |
| `Accounts.java` | Tách hồ sơ offline khỏi phiên Microsoft, tạo UUID cục bộ và lưu bằng AtomicFile |
| `Home.java`, `Login.java` | Giao diện Android tiếng Việt và đăng nhập qua luồng Microsoft của Amethyst |
| `Engine.java` | Kiểm tra SHA-256 và cài Java, tạo cấu hình, tách thư mục thế giới |
| `patches/amethyst-1.1.7.patch` | Điều chỉnh bộ chạy, loại nhật ký xác thực và hạn chế bộ nhớ Java ban đầu |
| `versions.json` | Mã phiên bản và địa chỉ metadata từ Mojang, không chứa game |

Tiến trình launcher xử lý tài khoản, bộ nhớ, Java và tệp cần tải. Khi đã sẵn sàng, Android mở MainActivity trong tiến trình game riêng. Backend chuẩn bị LWJGL, đồ họa, âm thanh, điều khiển cảm ứng và JVM. Dữ liệu phiên Microsoft được lưu trong vùng riêng của ứng dụng. Tính năng sao lưu Android của ứng dụng được tắt. Hãy đăng xuất trước khi bàn giao thiết bị.

## Tài khoản offline

Tên offline dùng 3–16 ký tự ASCII gồm chữ cái, chữ số và dấu gạch dưới. Rust kiểm tra toàn bộ chuỗi. Android chặn tên offline trùng nhau kể cả khi khác chữ hoa. Tệp riêng `offline-<UUID>.json` dùng tên khóa tách biệt với Microsoft. Mỗi lần tạo dùng một UUID mới. Đổi tên giữ nguyên UUID. Hồ sơ offline không chứa thông tin đăng nhập Microsoft.

Mỗi hồ sơ offline có thư mục `instances/offline/<UUID>/<phiên bản>/` riêng. Các bản đã tải dùng chung Java và dữ liệu cài đặt để tiết kiệm bộ nhớ. Dữ liệu demo dùng thư mục riêng. Xóa hồ sơ giữ lại thư mục thế giới, tên cũ không tự liên kết lại với dữ liệu đã tách.

Trạng thái Rust `local-files` chỉ được chọn nếu đủ chỗ, có Java đúng phiên bản, tệp JAR, JSON và dấu hoàn tất tải. Luồng này kiểm tra tệp ngay trên máy rồi mở tiến trình game. Luồng offline không gọi trình tải game hoặc làm mới phiên Microsoft. Người dùng vẫn có thể chủ động tải trước Java.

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

Để thử hồ sơ offline, tạo hồ sơ ở màn hình chính, tắt mạng, đóng hẳn ứng dụng rồi chạy lệnh trên. Trên bản debug, bài thử kiểm tra thư mục riêng và chuyển tên cùng UUID offline vào JVM. Dòng `Offline profile and isolated directory: OK` xác nhận các bước này hoàn tất. Tệp báo cáo chỉ ghi kết quả. Bài thử không cần Minecraft.

JVM khởi động bất đồng bộ. Nếu tệp chưa xuất hiện, chờ thêm rồi đọc lại. Dòng đầu trả về phiên bản Java. Lớp kiểm tra nằm riêng trong source set debug. Bản release không có Activity này.

## Kiểm tra giao diện offline

1. Trên máy ảo mới, tắt mạng, tạo `CCM_01` rồi mở lại ứng dụng. Kiểm tra tên và nút Chơi offline.
2. Thử tên ngắn, tên có ký tự lạ và tên trùng khác kiểu chữ. Chỉ các tên hợp lệ và chưa dùng được chấp nhận.
3. Tạo thêm hồ sơ, chuyển qua lại, đổi tên và kiểm tra thế giới vẫn nằm trong đúng thư mục.
4. Chọn bản chưa cài. Kiểm tra ứng dụng đề nghị đổi phiên bản hoặc tài khoản và không tự tải.
5. Xóa một hồ sơ thử. Kiểm tra hồ sơ khác cùng thư mục thế giới cũ vẫn còn.

## Trước khi công bố bản ổn định

- Kiểm tra đăng nhập, đăng xuất và làm mới phiên bằng tài khoản được cấp quyền.
- Xác nhận tải lại sau khi gián đoạn, kiểm tra tệp lỗi và dung lượng trống.
- Chạy từng nhóm Java trên điện thoại ARM64, kiểm tra hiển thị, tiếng, điều khiển, lưu và mở lại thế giới.
- Đo FPS và bộ nhớ theo GPU, bản game và chế độ. Kiểm tra thêm trên thiết bị dùng trang nhớ 16 KB.
