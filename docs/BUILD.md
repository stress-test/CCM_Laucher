# Build và kiểm tra APK

## Chuẩn bị

Các script dùng Bash trên Linux x86_64. Cài JDK 21, Python 3.10+, GNU patch, Rustup và Android command-line tools. Đặt `ANDROID_HOME` trỏ đến SDK của máy.

```bash
rustup toolchain install 1.85.1 --profile minimal --component rustfmt
rustup override set 1.85.1
rustup target add aarch64-linux-android x86_64-linux-android
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" \
  "platforms;android-35" "build-tools;35.0.0" "ndk;27.2.12479018" "platform-tools"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"
```

## Chạy

```bash
./build.sh arm64-v8a debug
"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/app-debug.apk
```

Để build cho máy ảo, thay ABI bằng `x86_64`. Chạy từng ABI lần lượt trong cùng thư mục. Gradle Wrapper 8.10.2 kiểm tra SHA-256 trước khi dùng bản phân phối. Kho Maven dùng Google, Maven Central và JitPack.

Lần đầu, script lấy hai tệp từ AngelAuraMC và lưu dưới `build/deps/`. Có thể chỉ định bản sao cục bộ bằng `AMETHYST_SOURCE` và `AMETHYST_APK`. Kiểm tra toàn vẹn vẫn được áp dụng. Khi một tệp tải dở gây lỗi, xóa riêng tệp đó trong bộ nhớ đệm rồi chạy lại. Không sửa mã băm chỉ để vượt qua lỗi kiểm tra.

- `tools/engine.py` kiểm tra commit cùng nội dung Java, tài nguyên và ba thư viện phụ trợ trong mã nguồn Amethyst. Bản vá tại `patches/` được áp dụng trong thư mục sinh tự động.
- `tools/assets.py` kiểm tra SHA-256 bản phát hành Amethyst rồi lấy các thư viện tương thích và tài nguyên cần thiết theo ABI. DEX của ứng dụng gốc không được nhập vào dự án.
- `tools/rust.sh` dùng Clang của NDK để liên kết thư viện Rust. `app/build/generated/` được tạo lại khi build. Không sửa thủ công nội dung tại đây.
- `qa/check_apk.py` kiểm tra kiến trúc ELF, các hàm JNI, danh sách phiên bản, thành phần đi kèm và việc loại mã kiểm thử khỏi bản release.

## Ký bản release

```bash
./build.sh arm64-v8a release
BT="$ANDROID_HOME/build-tools/35.0.0"
"$BT/apksigner" sign --ks "$HOME/keys/ccm.jks" --ks-key-alias ccm \
  --out CCM-Launcher-arm64.apk app/build/outputs/apk/release/app-release-unsigned.apk
"$BT/apksigner" verify --verbose --print-certs CCM-Launcher-arm64.apk
"$BT/zipalign" -c -v 4 CCM-Launcher-arm64.apk
sha256sum CCM-Launcher-arm64.apk
```

Lệnh mẫu giả định bạn đã có keystore riêng bên ngoài repo. Nếu chưa có, tạo một lần và sao lưu an toàn.

```bash
mkdir -p "$HOME/keys"
keytool -genkeypair -keystore "$HOME/keys/ccm.jks" -alias ccm \
  -keyalg RSA -keysize 3072 -validity 10000
```

Các bản cập nhật cài đè cần dùng cùng khóa. Tuyệt đối không commit keystore hoặc mật khẩu. Workflow CI tạo bản debug, không nắm khóa phát hành.

## Đăng bản thử nghiệm lên Releases

Workflow `Publish Android preview` chạy khi `.github/preview.json` thay đổi trên `main`. Chỉ dùng APK đã ký và đã kiểm tra trên máy build. Khóa ký luôn ở ngoài GitHub.

1. Chọn commit mã nguồn trên `main` đã qua CI. Đối chiếu phiên bản với `versionName` rồi build và ký như trên.
2. Dùng GitHub Git Blobs API để tạo blob từ APK đã ký, có thể chia thành nhiều phần theo thứ tự. Không đưa tệp nhị phân vào lịch sử nhánh. Blob tạm có thể bị thu hồi nên hãy giữ bản gốc và đăng ngay sau khi tải lên.
3. Cập nhật ghi chú trong `.github/preview.md` và liên kết README. Trong `.github/preview.json`, điền phiên bản, commit nguồn, SHA-256 của toàn bộ APK, SHA-256 của chứng chỉ ký và các mã blob theo thứ tự. Kiểm tra các giá trị trước khi gửi lên `main`.
4. Workflow kiểm tra SHA-256, chứng chỉ, phiên bản, cấu trúc APK rồi tạo bản thử nghiệm ở commit nguồn và đính kèm tệp kiểm tra. Nếu tag đã tồn tại, workflow dừng để tránh ghi đè bản đã phát hành.
