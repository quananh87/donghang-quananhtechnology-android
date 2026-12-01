# ĐÓNG HÀNG - QUAN ANH TECHNOLOGY (Android) - Bản 1.1 (có quét bằng camera điện thoại)

## Cách lấy file APK (không cần cài Android Studio)
1. Vào github.com, đăng nhập -> **New repository** -> đặt tên (vd: `donghang-android`) -> Create.
2. Giải nén file zip này, vào repo bấm **Add file -> Upload files**, kéo TOÀN BỘ nội dung thư mục
   (nhớ có cả thư mục ẩn `.github`) -> **Commit changes**.
3. Vào tab **Actions** -> workflow **Build APK** (tự chạy sau khi upload, hoặc bấm **Run workflow**).
   Chờ khoảng 5-10 phút đến khi có dấu tick xanh.
4. Bấm vào lần chạy đó -> kéo xuống mục **Artifacts** -> tải **DongHang-APK** -> giải nén ra file `.apk`.
5. Chép file `.apk` vào điện thoại, mở lên cài (cho phép "Cài ứng dụng từ nguồn không xác định").
   Nếu Actions báo đỏ: bấm vào bước bị lỗi, chép nội dung lỗi gửi lại cho em để sửa.

## Cài đặt trên điện thoại
- Cho phép **Thông báo** khi app hỏi (để chạy nền ổn định khi đang ghi).
- Cài đặt Android -> Pin -> app "Đóng Hàng - Quan Anh" -> **Không hạn chế / Không tối ưu hóa pin**.
- Điện thoại cùng Wi-Fi/LAN với camera.
- Ghép đôi máy quét Bluetooth ở chế độ **HID (bàn phím)**: Cài đặt -> Bluetooth -> ghép đôi như bàn phím.
  Mở tab ĐÓNG HÀNG, quét thử: dòng "Mã máy quét vừa nhận" phải hiện mã.

## Cách dùng
1. Tab **CẤU HÌNH**: nhập IP/tài khoản/mật khẩu 2 camera -> **LƯU & KẾT NỐI LẠI**. Chờ cả 2 hiện ONLINE.
2. Tab **ĐÓNG HÀNG**: quét mã vận đơn (hoặc bấm BẮT ĐẦU) -> app ghi 2 camera.
3. Đóng xong bấm **KẾT THÚC** -> video lưu vào `Movies/VideoDongHang`.
4. Bấm **TIẾP TỤC** (hoặc quét thẳng mã mới) cho đơn tiếp theo.
5. Tab **TÌM VIDEO**: nhập/quét mã để tìm và mở lại video.
Tên file: `MA123_2026-12-01_151602_tongthe.mp4` và `..._maqr.mp4`.

## Quét mã bằng camera điện thoại / máy tính bảng (mới ở bản 1.1)
- Tab ĐÓNG HÀNG -> tick **"Quét mã bằng camera điện thoại / máy tính bảng"** -> cho phép Camera.
- Đưa tem vận đơn (mã vạch thanh hoặc QR) vào khung, cách khoảng 15-25 cm, đủ sáng (có nút BẬT ĐÈN).
- Đọc được mã là tự bắt đầu ghi. Cùng một mã còn nằm trong khung thì không quét lại; đưa tem khác vào là nhận mã mới.
- Mã ngắn hơn 6 ký tự bị bỏ qua (tránh quét nhầm mã sản phẩm).
- Đang ghi mà đã có mã thì quét mã khác bằng camera sẽ bị bỏ qua (không báo lỗi); muốn đơn mới bấm KẾT THÚC.
- Vẫn dùng được máy quét Bluetooth song song.
- Nên gác máy lên giá đỡ cố định; màn hình phải đang sáng và app ở phía trước khi quét.
