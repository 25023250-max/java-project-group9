# Thiệp cưới online

Trang web tĩnh, mở trực tiếp bằng `index.html` hoặc chạy qua một web server cục bộ.

## Chạy thử

```powershell
cd wedding-invitation
java -m jdk.httpserver -p 4173
```

Sau đó mở `http://localhost:4173`.

## Tùy chỉnh nhanh

- Tên và ngày cưới: sửa object `wedding` ở đầu `script.js`.
- Nội dung, địa chỉ và lịch trình: sửa trực tiếp trong `index.html`.
- Tự chọn và lưu ảnh trên thiết bị: mở `http://localhost:4173/?edit=1`, bấm **Thay ảnh** rồi chọn riêng ảnh bìa, ảnh câu chuyện và 3 ảnh thư viện.
- Ảnh chọn bằng màn hình **Thay ảnh** được lưu trong IndexedDB của trình duyệt và chỉ có hiệu lực trên đúng trình duyệt/thiết bị đó.
- Ảnh đại diện khi chia sẻ link: thay file `assets/wedding-hero-custom.png`. Ảnh này được dùng bởi thẻ Open Graph trong `index.html`.
- Thẻ xem trước chỉ hoạt động khi website được đăng lên một địa chỉ Internet công khai; link `localhost` chỉ dùng trên máy đang chạy trang.
- RSVP hiện lưu trong `localStorage` của trình duyệt. Khi triển khai thật, có thể nối form với Google Sheets, Formspree hoặc một API riêng.
