# Bidding App - Hệ thống đấu giá JavaFX

## Mô tả bài toán và phạm vi hệ thống

Dự án xây dựng hệ thống đấu giá trực tuyến theo mô hình client/server. Người bán có thể đăng sản phẩm lên sàn đấu giá, quản trị viên duyệt hoặc từ chối sản phẩm, người mua tham gia đặt giá, dùng auto-bid, thanh toán sau khi thắng đấu giá và theo dõi lịch sử ví.

Phạm vi hệ thống gồm:

- Ứng dụng desktop JavaFX cho Admin, Seller và Bidder.
- Server TCP Socket xử lý đăng nhập, đăng ký, đấu giá realtime, ví tiền và đơn hàng.
- Lưu trữ dữ liệu bằng MySQL.
- HTTP image server nội bộ để upload và truy cập ảnh sản phẩm.
- File `.jar` riêng cho server và client để chạy trên nhiều máy.

## Công nghệ sử dụng và yêu cầu cài đặt

Công nghệ sử dụng:

- Java 21
- JavaFX 21
- Maven
- MySQL
- TCP Socket
- HTTP server nội bộ
- Jackson Databind
- MySQL Connector/J
- JUnit 5
- H2 Database cho test

Yêu cầu cài đặt:

- Máy chạy server cần có Java và MySQL.
- Máy chạy client cần có Java.
- MySQL cần có database `duanlon` được tạo từ file `database/schema.sql`.
- Máy client phải kết nối được tới IP máy server `26.52.25.220` qua port `1234`.
- Nếu bật firewall trên máy server, cần cho phép port `1234` và `1235`.

## Cấu trúc thư mục

```text
java-project-group9/
|-- database/
|   |-- schema.sql
|   `-- migrations/
|-- jars/
|   |-- biddingapp-client.jar
|   `-- biddingapp-server.jar
|-- src/
|   |-- main/
|   |   |-- java/
|   |   |   |-- module-info.java
|   |   |   `-- com/biddingapp/
|   |   |       |-- client/
|   |   |       |   |-- App.java
|   |   |       |   |-- MainClient.java
|   |   |       |   |-- SocketClient.java
|   |   |       |   |-- ImageUploadClient.java
|   |   |       |   |-- controller/
|   |   |       |   |   |-- AdminController.java
|   |   |       |   |   |-- BidderController.java
|   |   |       |   |   |-- SellerController.java
|   |   |       |   |   |-- LoginController.java
|   |   |       |   |   `-- RegisterController.java
|   |   |       |   |-- helper/
|   |   |       |   |   `-- ModernUI.java
|   |   |       |   |-- state/
|   |   |       |   |   `-- ClientStateStore.java
|   |   |       |   |-- view/
|   |   |       |   |   |-- Launcher.java
|   |   |       |   |   |-- HelloApplication.java
|   |   |       |   |   |-- LoginUI.java
|   |   |       |   |   `-- RegisterUI.java
|   |   |       |   `-- viewmodel/
|   |   |       |       `-- ProductTableItem.java
|   |   |       |-- common/
|   |   |       |   |-- NetworkConfig.java
|   |   |       |   |-- network/
|   |   |       |   |   `-- SocketMessage.java
|   |   |       |   |-- security/
|   |   |       |   |   |-- AccountValidation.java
|   |   |       |   |   `-- PasswordHasher.java
|   |   |       |   `-- domain/
|   |   |       |       |-- account/
|   |   |       |       |-- auction/
|   |   |       |       `-- product/
|   |   |       |-- database/
|   |   |       |   |-- DatabaseConnection.java
|   |   |       |   |-- DatabaseSettings.java
|   |   |       |   |-- DatabaseStore.java
|   |   |       |   `-- dao/
|   |   |       |       |-- UserDao.java
|   |   |       |       |-- ProductDao.java
|   |   |       |       |-- AuctionModelDao.java
|   |   |       |       |-- BidDao.java
|   |   |       |       |-- OrderDao.java
|   |   |       |       |-- WalletDao.java
|   |   |       |       `-- WalletTransactionDao.java
|   |   |       |-- model/
|   |   |       |   |-- User.java
|   |   |       |   |-- Product.java
|   |   |       |   |-- Auction.java
|   |   |       |   |-- Bid.java
|   |   |       |   |-- Order.java
|   |   |       |   |-- Wallet.java
|   |   |       |   `-- WalletTransaction.java
|   |   |       |-- server/
|   |   |       |   |-- AuctionServer.java
|   |   |       |   |-- ImageHttpServer.java
|   |   |       |   |-- controller/
|   |   |       |   |-- dao/
|   |   |       |   |-- persistence/
|   |   |       |   `-- service/
|   |   |       `-- service/
|   |   |           |-- AuctionService.java
|   |   |           |-- WalletService.java
|   |   |           |-- OrderService.java
|   |   |           |-- NotificationService.java
|   |   |           `-- DomainMapper.java
|   |   `-- resources/
|   |       |-- com/biddingapp/client/view/
|   |       |   |-- Admin-View.fxml
|   |       |   |-- Bidder-View.fxml
|   |       |   |-- Seller-View.fxml
|   |       |   |-- Login-View.fxml
|   |       |   |-- Register-View.fxml
|   |       |   `-- auction-pro.css
|   |       `-- sounds/
|   |           |-- bid.mp3
|   |           `-- win.mp3
|   `-- test/
|       `-- java/
|           |-- AccountSecurityTest.java
|           |-- AuctionRecoveryTest.java
|           |-- AuctionSessionRepositoryTest.java
|           |-- BiddingServiceTest.java
|           |-- ProxyBidCalculatorTest.java
|           `-- SocketMessageTest.java
|-- pom.xml
|-- README.md
|-- mvnw
`-- mvnw.cmd
```

## Vị trí các file `.jar`

Hai file `.jar` dùng để chạy chương trình nằm trong thư mục:

```text
jars/
```

Cụ thể:

```text
jars/biddingapp-server.jar
jars/biddingapp-client.jar
```

## Hướng dẫn chạy Server/Client

Server chạy trên máy chính có IP:

```text
26.52.25.220
```

Port server:

```text
1234
```

Port image server:

```text
1235
```

### Chạy server trên máy chính

Mở terminal trong thư mục `jars`, sau đó chạy:

```powershell
java -jar .\jars\biddingapp-server.jar
```


### Chạy client

Mở terminal trong thư mục chứa file `biddingapp-client.jar`, sau đó chạy:
- Với Windows PowerShell:

```powershell
java "-Dbiddingapp.server.host=26.52.25.220" "-Dbiddingapp.server.port=1234" -jar .\jars\biddingapp-client.jar
```
- Với Linux/MacOS:

```bash
java "-Dbiddingapp.server.host=26.52.25.220" "-Dbiddingapp.server.port=1234" -jar ./jars/biddingapp-client.jar
```

Lưu ý:

- Server phải chạy trước client.
- Tham số `-Dbiddingapp.server.host=26.52.25.220` và `-Dbiddingapp.server.port=1234` phải đặt trước `-jar`.
- Nếu client báo `Connection refused`, cần kiểm tra server đã chạy chưa, IP có đúng không hoặc firewall có chặn port `1234` không.

## Danh sách chức năng đã hoàn thành

### Người dùng

- Đăng ký / Đăng nhập.
- Phân quyền tài khoản Admin, Seller, Bidder.
- Mã hóa mật khẩu bằng PBKDF2.
- Quản lý trạng thái tài khoản.
- Nạp số dư tài khoản.
- Rút số dư tài khoản.
- Xem ví tiền và lịch sử giao dịch ví.

### Sản phẩm và đấu giá

- Đăng sản phẩm lên đấu giá.
- Hỗ trợ nhóm sản phẩm/domain: Electronics, Art, Vehicle.
- Xem danh sách phiên đấu giá đang chờ duyệt, đang diễn ra và đã kết thúc.
- Xem chi tiết phiên đấu giá: giá hiện tại, thời gian còn lại, người đang dẫn đầu, lịch sử đặt giá.
- Đặt giá thầu thủ công.
- Đặt giá thầu tự động auto-bid theo mức tối đa.
- Cập nhật giá, thời gian và lịch sử bid realtime qua socket.
- Seller xem danh sách sản phẩm đã đăng.
- Bidder xem lịch sử giá thầu và danh sách đơn thắng đấu giá.

### Thanh toán và thông báo

- Tạo đơn hàng sau khi phiên đấu giá kết thúc có người thắng.
- Xử lý thanh toán sau khi thắng đấu giá.
- Cập nhật ví người mua và người bán khi thanh toán.
- Hoàn tiền khi hủy đơn hàng đã thanh toán.
- Cập nhật lịch sử giao dịch ví khi nạp, rút, thanh toán và hoàn tiền.
- Hệ thống thông báo trong app cho đấu giá, bid, thanh toán, giao hàng và hệ thống.

### Quản trị Admin

- Dashboard thống kê người dùng, phiên đấu giá, doanh thu.
- Duyệt / Từ chối sản phẩm chờ duyệt.
- Quản lý phiên đấu giá.
- Quản lý người dùng.
- Khóa / Mở khóa tài khoản.
- Theo dõi thống kê và lịch sử bid realtime.

### Tính năng nâng cao

- Auto-bidding: đặt giá tự động theo max bid và bước giá.
- Anti-sniping: tự động gia hạn thời gian khi có bid vào cuối phiên.
- Biểu đồ lịch sử giá realtime bằng JavaFX `LineChart`.
- Realtime update qua TCP Socket.
- Xử lý cạnh tranh bid bằng `ReentrantLock` theo từng phiên.
- Lưu trữ và khôi phục trạng thái đấu giá từ MySQL.
- Unit test bằng JUnit 5 và H2.

### Kiến trúc và pattern

- Client/Server qua TCP Socket.
- Message socket dạng JSON thông qua `SocketMessage`.
- DAO layer cho MySQL.
- Service layer cho nghiệp vụ đấu giá, ví tiền, đơn hàng và thông báo.
- Áp dụng các hướng thiết kế: Singleton-style state store, Factory/domain mapper, Observer-style realtime UI update, Strategy-style auto-bid/proxy bid logic.

## Link báo cáo PDF và video demo

- Báo cáo PDF: <https://drive.google.com/file/d/12zG4ONmhRrCHGwiNfHQQ49r4jv1w1AT1/view?usp=sharing>
- Video demo: <https://drive.google.com/file/d/1slL15r9LEq-5vBC_PyiYfV6P32V3lHMl/view?usp=sharing>