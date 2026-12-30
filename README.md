# CCM Launcher · Lá Launcher

[![Android](https://github.com/stress-test/CCM_Laucher/actions/workflows/android.yml/badge.svg)](https://github.com/stress-test/CCM_Laucher/actions/workflows/android.yml)
![Android 10+](https://img.shields.io/badge/Android-10%2B-335F4B)
![Rust](https://img.shields.io/badge/Rust-1.85.1-894E39)
[![LGPLv3](https://img.shields.io/badge/license-LGPLv3-blue)](LICENSE)

**[⬇ Tải APK v0.1.1 · Android ARM64 · 16,53 MiB](https://github.com/stress-test/CCM_Laucher/releases/download/v0.1.1/CCM-Launcher-0.1.1-arm64.apk)**  ·  [Xem Releases](https://github.com/stress-test/CCM_Laucher/releases)

Launcher Minecraft Java Edition cho Android, giao diện tiếng Việt. Tên hiển thị trên điện thoại là **Lá Launcher**. Bản thử nghiệm 0.1.1 dùng Rust để chọn Java, giới hạn bộ nhớ, áp dụng cấu hình đồ họa và quyết định bước khởi chạy. Phần Android dùng Java và bộ chạy game Amethyst/PojavLauncher.

<p align="center">
  <img src="docs/home.png" width="30%" alt="Màn hình chính của Lá Launcher">
  &nbsp;
  <img src="docs/accounts.png" width="30%" alt="Chọn tài khoản offline hoặc Microsoft">
  &nbsp;
  <img src="docs/settings.png" width="30%" alt="Chỉnh RAM, độ phân giải và trình kết xuất">
</p>

## Cài và chơi

1. Mở [Releases](https://github.com/stress-test/CCM_Laucher/releases/tag/v0.1.1), trong **Assets** chọn [CCM-Launcher-0.1.1-arm64.apk](https://github.com/stress-test/CCM_Laucher/releases/download/v0.1.1/CCM-Launcher-0.1.1-arm64.apk) và cài trên điện thoại Android 10 trở lên có hỗ trợ ARM64. Bản này dùng chữ ký thử nghiệm.
2. Chọn phiên bản Vanilla. Với máy ít RAM, thử **1.16.5** và **Tiết kiệm** trước. Nhấn **Tải trước Java** nếu muốn chuẩn bị bộ chạy mà chưa đăng nhập.
3. Nhấn **Chọn tài khoản → Đăng nhập Microsoft** và dùng tài khoản Microsoft có quyền chơi Minecraft Java Edition. Sau khi đăng nhập, chọn **Tải và chơi**. Lần đầu cần mạng và nên để trống ít nhất 1 GB. Giữ ứng dụng mở trong lúc tải.
4. Khi đổi phiên bản, launcher dùng thư mục thế giới riêng. Sao lưu thư mục `Android/data/vn.lamine.mobile/files/instances/` trước khi gỡ app hoặc chuyển giữa các APK có chữ ký khác nhau.

APK chỉ chứa launcher và thư viện tương thích. Java và dữ liệu game được tải riêng. Không cần cài một ứng dụng launcher khác.

## Chơi offline

1. Chạm vào ô tài khoản, chọn **＋ Thêm tài khoản offline**. Bạn có thể tạo hồ sơ ngay cả khi mất mạng.
2. Nhập tên dài 3–16 ký tự gồm chữ cái A–Z, a–z, chữ số hoặc dấu gạch dưới. Nhấn **Tạo và sử dụng**.
3. Chọn phiên bản đã cài và bấm **Chơi offline**. Để tải game lần đầu, cần dùng tài khoản Microsoft có quyền chơi và cài Java tương ứng. Hồ sơ offline không dùng được cho máy chủ yêu cầu xác thực Microsoft.

Mở lại ô tài khoản để chuyển hồ sơ hoặc đổi tên. Đổi tên giữ nguyên thế giới. Các thế giới offline lưu riêng tại `instances/offline/<UUID>/<phiên bản>/`. Xóa hồ sơ giữ lại thư mục này. Nếu tạo lại cùng tên, bạn sẽ có UUID mới.

## Phiên bản trong danh sách

| Java | Minecraft Vanilla |
| --- | --- |
| 8 | 1.8.9, 1.12.2, 1.16.5 |
| 17 | 1.18.2, 1.19.4, 1.20.1, 1.20.4 |
| 21 | 1.20.6, 1.21.1, 1.21.4, 1.21.8, 1.21.11 |

| Chế độ | Độ phân giải mặc định | Giới hạn FPS | Tầm nhìn tối đa |
| --- | ---: | ---: | ---: |
| Tiết kiệm | 55% | 40 | 4 chunks |
| Cân bằng | 70% | 60 | 6 chunks |
| Sắc nét | 90% | 90 | 9 chunks |

Rust hạ tầm nhìn khi RAM cấp cho Java thấp. Mức FPS trên giao diện là giới hạn đặt trong cấu hình. Tốc độ thực tế tùy GPU, bộ nhớ, bản game và nhiệt độ thiết bị. Vào **Tùy chỉnh** để đổi RAM, độ phân giải hoặc chuyển giữa Krypton và MobileGlues.

Các bản debug dành cho nhà phát triển có trong [GitHub Actions](https://github.com/stress-test/CCM_Laucher/actions/workflows/android.yml). Chọn x86_64 cho máy ảo. Chữ ký debug có thể khác bản tải từ Releases.

## Build trên Linux

Cần JDK 21, Rust 1.85.1, Android SDK 35, Build Tools 35.0.0, NDK r27c, Python 3 và GNU patch. Xem [hướng dẫn build và ký APK](docs/BUILD.md).

```bash
git clone https://github.com/stress-test/CCM_Laucher.git
cd CCM_Laucher
rustup target add aarch64-linux-android
./build.sh arm64-v8a debug
```

Đầu ra nằm ở `app/build/outputs/apk/debug/app-debug.apk`. Script tải thành phần mã nguồn mở có kiểm tra mã băm, biên dịch Rust qua JNI, chạy kiểm thử rồi kiểm tra nội dung APK. Dùng script trước khi mở dự án trong Android Studio để tạo các thư mục phụ thuộc.

## Trạng thái kiểm thử

- Tám bài kiểm thử Rust chạy trên máy build.
- Khi tắt Wi-Fi và dữ liệu di động trên máy ảo Android 11, đã tạo hai hồ sơ offline, chọn lại hồ sơ sau khi khởi động lại ứng dụng và xác nhận Java 8 nhận đúng thông tin hồ sơ trong thư mục riêng bằng chương trình kiểm thử.
- Đã cài bản thử nghiệm trên máy ảo Android 11 x86_64, đổi phiên bản, lưu cấu hình, cài Java 8 từ gói đã tải sẵn và chạy chương trình Java kiểm thử qua JVM tích hợp.
- Chưa xác minh đăng nhập Microsoft, tải toàn bộ game, vào thế giới hoặc đo FPS trên điện thoại ARM64. Một số thư viện native của dự án gốc dùng căn chỉnh 4 KB. Chưa xác minh máy có trang nhớ 16 KB.

Xem [kiến trúc và cách kiểm thử](docs/ARCHITECTURE.md) và [lịch sử thay đổi](CHANGELOG.md). Khi báo lỗi, ghi rõ thiết bị, phiên bản Android, bản game và bước gây lỗi. Không gửi token, cookie, dữ liệu tài khoản hay tệp khóa ký.

## Giấy phép

Bản phát triển độc lập dựa trên [Amethyst Android 1.1.7](https://github.com/AngelAuraMC/Amethyst-Android/tree/1.1.7), PojavLauncher và Boardwalk. Xem [NOTICE](NOTICE.md), [LGPL v3](LICENSE) và [GPL v3](COPYING). Các thư viện giữ giấy phép tương ứng.

Dự án không liên kết với Mojang hoặc Microsoft. Minecraft thuộc các chủ sở hữu tương ứng.
