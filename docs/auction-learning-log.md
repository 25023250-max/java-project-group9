# Auction Learning Log

> Lưu ý: các mục bên dưới ghi lại kiến trúc cũ. Runtime hiện tại dùng
> `com.biddingapp.server.AuctionServer`, JSON socket và `ClientStateStore`.

File này dùng để lưu tiến độ học hệ thống đấu giá theo từng buổi. Mỗi lần học xong một phần, mình sẽ cập nhật lại:

- Phần đã học
- File/code đã đọc
- Luồng xử lý đã hiểu
- Câu hỏi còn vướng
- Việc nên học tiếp theo

## Cách dùng

Khi bắt đầu một buổi học, nói với Codex:

```text
Hôm nay học phần <tên phần>
```

Khi kết thúc buổi học, nói:

```text
Ghi lại hôm nay tôi đã học những gì
```

Codex sẽ cập nhật file này để lần sau học tiếp đúng mạch.

## Bản Đồ Hệ Thống

Hệ thống hiện tại có các nhóm chính:

| Nhóm | Vai trò | File chính |
| --- | --- | --- |
| Model | Định nghĩa dữ liệu và trạng thái | `src/main/java/com/biddingapp/model` |
| Store | Lưu dữ liệu demo trong RAM | `src/main/java/com/biddingapp/service/DemoDataStore.java` |
| Service | Xử lý nghiệp vụ đấu giá, ví, đơn hàng, thông báo | `src/main/java/com/biddingapp/service` |
| Socket server | Nhận lệnh realtime và broadcast cho client | `src/main/java/com/biddingapp/sever/AuctionSever.java` |
| Socket client | Nhận/gửi message giữa UI và server | `src/main/java/com/biddingapp/client/SocketClient.java` |
| UI Admin | Duyệt sản phẩm, quản lý phiên, user, ví | `src/main/java/com/biddingapp/client/view/AdminController.java` |
| UI Seller | Đăng sản phẩm, theo dõi sản phẩm, xử lý người thắng | `src/main/java/com/biddingapp/client/view/SellerController.java` |
| UI Bidder | Xem sàn, đặt giá, ví, sản phẩm đã thắng | `src/main/java/com/biddingapp/client/view/BidderController.java` |

## Kế Hoạch Học Theo Ngày

### Ngày 1 - Tổng quan vai trò và dữ liệu

Mục tiêu:

- Hiểu 3 vai trò: Admin, Seller, Bidder
- Hiểu các trạng thái chính trong `DomainEnums`
- Hiểu dữ liệu nền nằm trong `DemoDataStore`

File cần đọc:

- `src/main/java/com/biddingapp/model/DomainEnums.java`
- `src/main/java/com/biddingapp/model/User.java`
- `src/main/java/com/biddingapp/model/Product.java`
- `src/main/java/com/biddingapp/model/Auction.java`
- `src/main/java/com/biddingapp/service/DemoDataStore.java`

Trạng thái: Chưa học

### Ngày 2 - Seller đăng sản phẩm

Mục tiêu:

- Hiểu form đăng sản phẩm
- Hiểu cách tạo `Product` và `Auction`
- Hiểu message `POST_PRODUCT`

File cần đọc:

- `src/main/java/com/biddingapp/client/view/SellerController.java`
- `src/main/java/com/biddingapp/service/AuctionService.java`
- `src/main/java/com/biddingapp/sever/AuctionSever.java`

Trạng thái: Chưa học

### Ngày 3 - Admin duyệt hoặc từ chối phiên

Mục tiêu:

- Hiểu luồng duyệt sản phẩm
- Hiểu message `APPROVE` và `REJECT`
- Hiểu cách phiên chuyển sang trạng thái đang đấu giá

File cần đọc:

- `src/main/java/com/biddingapp/client/view/AdminController.java`
- `src/main/java/com/biddingapp/service/AuctionService.java`
- `src/main/java/com/biddingapp/sever/AuctionSever.java`

Trạng thái: Chưa học

### Ngày 4 - Bidder đặt giá

Mục tiêu:

- Hiểu validate giá bid
- Hiểu giữ tiền trong ví
- Hiểu message `BID_REQUEST` và `PRICE_UPDATE`

File cần đọc:

- `src/main/java/com/biddingapp/client/view/BidderController.java`
- `src/main/java/com/biddingapp/service/AuctionService.java`
- `src/main/java/com/biddingapp/service/WalletService.java`
- `src/main/java/com/biddingapp/sever/AuctionSever.java`

Trạng thái: Chưa học

### Ngày 5 - Kết thúc phiên và tạo đơn hàng

Mục tiêu:

- Hiểu countdown realtime
- Hiểu cách xác định người thắng
- Hiểu tạo order sau khi thắng

File cần đọc:

- `src/main/java/com/biddingapp/sever/AuctionSever.java`
- `src/main/java/com/biddingapp/service/AuctionService.java`
- `src/main/java/com/biddingapp/service/OrderService.java`

Trạng thái: Chưa học

### Ngày 6 - Giao tiếp realtime socket

Mục tiêu:

- Hiểu protocol dạng text phân tách bằng `;`
- Biết client gửi message nào
- Biết server broadcast message nào
- Biết mỗi controller xử lý message ra sao

File cần đọc:

- `src/main/java/com/biddingapp/client/SocketClient.java`
- `src/main/java/com/biddingapp/sever/AuctionSever.java`

Trạng thái: Chưa học

### Ngày 7 - Tổng hợp và tìm điểm cần cải thiện

Mục tiêu:

- Vẽ lại luồng toàn hệ thống
- Ghi các vấn đề kỹ thuật
- Lên danh sách cải tiến nếu muốn phát triển tiếp

Chủ đề cần kiểm tra:

- Dữ liệu hiện đang lưu trong RAM, chưa có database thật
- Logic local trong `AuctionService` và logic realtime trong `AuctionServer` đang song song
- Socket protocol dựa vào tên sản phẩm và dấu `;`, dễ lỗi nếu tên chứa ký tự đặc biệt
- Package đang đặt là `sever`, có thể là lỗi chính tả của `server`

Trạng thái: Chưa học

## Nhật Ký Học

### 2026-05-19 - Khởi tạo kế hoạch

Đã tạo kế hoạch học hệ thống đấu giá theo từng phần.

Đã xác định hệ thống có hai nhánh logic quan trọng:

- Nhánh local: `AuctionService` + `DemoDataStore`
- Nhánh realtime: `AuctionServer` + `SocketClient`

Cần luôn phân biệt lỗi hoặc hành vi đang nằm ở nhánh nào.
