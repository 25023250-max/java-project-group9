# Hướng Dẫn Đọc Hiểu Code Bidding App

> Lưu ý: tài liệu học tập này mô tả kiến trúc cũ trước refactor. Runtime hiện tại
> dùng `com.biddingapp.server.AuctionServer`, JSON socket và
> `com.biddingapp.client.state.ClientStateStore`.

Tài liệu này tổng hợp cách đọc hiểu dự án theo **luồng chạy thực tế**. Mục tiêu là giúp bạn biết nên đọc file nào trước, file đó làm gì, dữ liệu đi qua đâu, và khi người dùng thao tác trên giao diện thì code chạy như thế nào.

## 1. Bức Tranh Tổng Quan

Dự án là app đấu giá dùng JavaFX, socket và MySQL.

Luồng tổng quát:

```text
Người dùng thao tác trên JavaFX
        |
        v
Controller xử lý sự kiện
        |
        v
Service xử lý nghiệp vụ
        |
        v
DemoDataStore / DAO / MySQL
        |
        v
SocketClient gửi lệnh realtime
        |
        v
AuctionSever nhận lệnh và broadcast cho các client
        |
        v
Các màn hình Admin / Seller / Bidder cập nhật UI
```

Trong dự án hiện tại có 4 nhóm chính:

```text
client/        Giao diện JavaFX, controller, socket client
service/       Logic nghiệp vụ: đấu giá, ví, đơn hàng, thông báo
database/      Kết nối MySQL và DAO
sever/         Socket server realtime
model/         Các class dữ liệu chính của app
```

Lưu ý: thư mục `sever` đang bị viết sai chính tả, đúng ra nên là `server`. Hiện chưa đổi để tránh làm vỡ package.

## 2. Những File Quan Trọng Nhất

Nên đọc 7 file này trước:

```text
src/main/java/com/biddingapp/client/view/Launcher.java
src/main/java/com/biddingapp/client/SocketClient.java
src/main/java/com/biddingapp/sever/AuctionSever.java
src/main/java/com/biddingapp/service/DemoDataStore.java
src/main/java/com/biddingapp/service/AuctionService.java
src/main/java/com/biddingapp/service/WalletService.java
database/schema.sql
```

Vai trò từng file:

```text
Launcher.java
  Điểm bắt đầu app JavaFX. Tạo SocketClient rồi mở giao diện.

SocketClient.java
  Phía client của socket. Gửi lệnh lên server và nhận message realtime.

AuctionSever.java
  Socket server. Nhận nhiều client, xử lý REGISTER, POST_PRODUCT, BID_REQUEST, APPROVE...

DemoDataStore.java
  Kho dữ liệu trung gian. Mặc định nạp từ MySQL, có thể tắt database để dùng data mẫu trong RAM.

AuctionService.java
  Xử lý nghiệp vụ đấu giá: tạo phiên, duyệt, đặt giá, kết thúc phiên.

WalletService.java
  Xử lý ví: nạp tiền, rút tiền, tạm giữ tiền bid, hoàn tiền, thanh toán.

schema.sql
  Định nghĩa database MySQL: users, products, auctions, bids, wallets, orders...
```

## 3. Luồng Khởi Chạy App

File bắt đầu:

```text
src/main/java/com/biddingapp/client/view/Launcher.java
```

Luồng:

```text
Launcher.main()
  |
  |-- tạo SocketClient("localhost", 1234)
  |
  |-- gọi HelloApplication.main(args)
        |
        v
      mở JavaFX UI
```

Ý nghĩa:

```java
socketClient = new SocketClient("localhost", 1234);
HelloApplication.main(args);
```

Điều này có nghĩa là app JavaFX luôn cố kết nối socket server ở:

```text
localhost:1234
```

Vì vậy nếu muốn realtime hoạt động, cần chạy `AuctionSever.java` trước hoặc song song.

## 4. Luồng Socket

Socket là phần giúp các màn hình cập nhật realtime.

Phía client:

```text
src/main/java/com/biddingapp/client/SocketClient.java
```

Phía server:

```text
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Luồng đơn giản:

```text
JavaFX Controller
  |
  | gửi chuỗi lệnh
  v
SocketClient
  |
  | TCP socket
  v
AuctionSever
  |
  | xử lý lệnh
  v
broadcast message
  |
  v
SocketClient các máy khác nhận
  |
  v
Controller cập nhật UI
```

Các lệnh socket đang dùng:

```text
REGISTER;username;password;fullName;email;role
LOGIN;username;password
POST_PRODUCT;name;price;step;minutes;image
BID_REQUEST;productName;amount
APPROVE;productName
REJECT;productName
RELOAD
DEPOSIT_REQUEST;amount
ORDER_UPDATE;productName;paymentStatus;shippingStatus;orderStatus
```

Các message server gửi về:

```text
REGISTER_SUCCESS;username;role
LOGIN_SUCCESS;userId;username;role
ADD;name;price;remainingSeconds;image;approved;startTime;endTime;bidStep;seller;status
PRICE_UPDATE;productName;amount;bidder;bidCount
APPROVED;productName
REJECT;productName
TIME;productName;remainingSeconds
BALANCE_UPDATE;username;balance
AUCTION_FINISH;productName;winner;phone;address;price;image
ERROR;message
```

## 5. Luồng Đăng Ký Tài Khoản

File client:

```text
src/main/java/com/biddingapp/client/controller/RegisterController.java
```

File server:

```text
src/main/java/com/biddingapp/sever/AuctionSever.java
```

File database:

```text
src/main/java/com/biddingapp/database/dao/UserDao.java
src/main/java/com/biddingapp/database/dao/WalletDao.java
database/schema.sql
```

Luồng:

```text
Người dùng nhập form đăng ký
  |
  v
RegisterController.onRegisterClick()
  |
  v
SocketClient.send("REGISTER;username;password;fullName;email;role")
  |
  v
AuctionSever.handleRegister()
  |
  |-- kiểm tra username trùng
  |-- kiểm tra email trùng
  |-- tạo User
  |-- tạo Wallet
  |
  v
MySQL:
  users
  wallets
```

Sau khi đăng ký, kiểm tra MySQL:

```sql
USE duanlon;

SELECT id, username, full_name, email, password, role, status
FROM users
ORDER BY created_at DESC;
```

Lưu ý: tài khoản mới lưu mật khẩu dạng PBKDF2. Ba tài khoản seed cũ vẫn dùng
`123` và được tự động nâng cấp sang PBKDF2 sau lần đăng nhập thành công đầu tiên.

## 6. Luồng Đăng Nhập

File:

```text
src/main/java/com/biddingapp/client/controller/LoginController.java
```

Luồng:

```text
Người dùng nhập username/password
  |
  v
LoginController.onLoginButtonClick()
  |
  v
SocketClient.send("LOGIN;username;password")
  |
  v
AuctionSever kiểm tra bảng users trong MySQL
  |
  v
LOGIN_SUCCESS;userId;username;role
  |
  v
mở Admin-View / Seller-View / Bidder-View theo role từ MySQL
```

Server từ chối tài khoản sai mật khẩu, tài khoản bị khóa và các lệnh socket
không phù hợp với role đã đăng nhập.

## 7. Luồng Seller Đăng Sản Phẩm

File chính:

```text
src/main/java/com/biddingapp/client/controller/SellerController.java
src/main/java/com/biddingapp/service/AuctionService.java
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Luồng:

```text
Seller nhập thông tin sản phẩm
  |
  v
SellerController.submitProduct()
  |
  |-- gọi AuctionService.createProductAndAuction()
  |-- lưu Product + Auction vào DemoDataStore / MySQL
  |
  v
SocketClient.send("POST_PRODUCT;...")
  |
  v
AuctionSever.handlePostProduct()
  |
  v
broadcast ADD cho Admin/Seller/Bidder
  |
  v
các controller nhận ADD và cập nhật bảng sản phẩm
```

Ý nghĩa nghiệp vụ:

```text
Sản phẩm mới chưa được đấu giá ngay.
Nó ở trạng thái chờ admin duyệt.
```

## 8. Luồng Admin Duyệt Sản Phẩm

File chính:

```text
src/main/java/com/biddingapp/client/controller/AdminController.java
src/main/java/com/biddingapp/service/AuctionService.java
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Luồng:

```text
Admin chọn sản phẩm chờ duyệt
  |
  v
AdminController gọi approve
  |
  |-- AuctionService.approveAuction()
  |-- cập nhật Product ACTIVE
  |-- cập nhật Auction ACTIVE
  |
  v
SocketClient.send("APPROVE;productName")
  |
  v
AuctionSever.handleApprove()
  |
  v
broadcast APPROVED + ADD
  |
  v
Bidder/Seller/Admin thấy sản phẩm đã active
```

## 9. Luồng Bidder Đặt Giá

File chính:

```text
src/main/java/com/biddingapp/client/controller/BidderController.java
src/main/java/com/biddingapp/service/AuctionService.java
src/main/java/com/biddingapp/service/WalletService.java
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Luồng:

```text
Bidder nhập giá
  |
  v
BidderController
  |
  |-- gọi AuctionService.placeBid()
  |     |
  |     |-- kiểm tra phiên có ACTIVE không
  |     |-- kiểm tra giá mới đủ lớn không
  |     |-- kiểm tra bidder không phải seller
  |     |-- WalletService.holdBid()
  |     |-- tạo Bid
  |     |-- cập nhật currentPrice
  |
  v
SocketClient.send("BID_REQUEST;productName;amount")
  |
  v
AuctionSever.handleBidRequest()
  |
  v
broadcast PRICE_UPDATE
  |
  v
Admin/Seller/Bidder cập nhật giá mới realtime
```

Các rule quan trọng:

```text
Giá mới >= giá hiện tại + bước giá tối thiểu
Bidder phải đủ tiền
Seller không được bid sản phẩm của chính mình
Người bị vượt giá được hoàn tiền tạm giữ
Người đang dẫn đầu bị tạm giữ tiền bid
```

## 10. Luồng Kết Thúc Đấu Giá

Có 2 nơi liên quan:

```text
AuctionService.refreshAuctionStatuses()
AuctionSever.startAuctionClock()
```

Luồng trong service:

```text
refreshAuctionStatuses()
  |
  |-- nếu phiên ACTIVE và hết thời gian
  v
finishAuction()
  |
  |-- tìm bid cao nhất
  |-- set winnerId
  |-- chuyển auction sang AWAITING_PAYMENT
  |-- tạo order
```

Luồng trong socket server:

```text
Mỗi 1 giây server giảm remainingSeconds
  |
  v
TIME;productName;remainingSeconds
  |
  v
Nếu về 0:
  AUCTION_FINISH;...
  VICTORY;...
```

## 11. Luồng Ví

File:

```text
src/main/java/com/biddingapp/service/WalletService.java
```

Các thao tác:

```text
deposit()
  Nạp tiền vào ví

withdraw()
  Rút tiền khỏi ví

holdBid()
  Tạm giữ tiền khi đặt giá

releaseHold()
  Hoàn tiền khi bị vượt giá hoặc hủy phiên

capturePayment()
  Trừ tiền khi người thắng thanh toán

refund()
  Hoàn tiền đơn hàng
```

Các bảng MySQL liên quan:

```text
wallets
wallet_transactions
```

## 12. Luồng Đơn Hàng

File:

```text
src/main/java/com/biddingapp/service/OrderService.java
```

Luồng:

```text
Phiên đấu giá có người thắng
  |
  v
OrderService.createOrderForAuction()
  |
  v
tạo Order với trạng thái AWAITING_PAYMENT
  |
  v
Bidder thanh toán
  |
  v
payOrder()
  |
  v
Seller giao hàng
  |
  v
markShipping()
  |
  v
Buyer xác nhận nhận hàng
  |
  v
confirmReceived()
```

Các bảng liên quan:

```text
orders
wallets
notifications
```

## 13. Database Và DAO

File schema:

```text
database/schema.sql
```

Các bảng chính:

```text
users
categories
products
auctions
bids
wallets
wallet_transactions
orders
notifications
reports
reviews
admin_logs
```

Các class kết nối:

```text
DatabaseConnection.java
DatabaseSettings.java
DatabaseStore.java
```

DAO:

```text
UserDao.java
CategoryDao.java
ProductDao.java
AuctionModelDao.java
BidDao.java
WalletDao.java
WalletTransactionDao.java
OrderDao.java
NotificationDao.java
AdminLogDao.java
```

Ý nghĩa:

```text
DAO là lớp chuyên làm việc với SQL.
Controller không nên gọi SQL trực tiếp.
Service nên gọi DAO khi cần đọc/ghi database.
```

## 14. Vì Sao Vẫn Còn DemoDataStore

File:

```text
src/main/java/com/biddingapp/service/DemoDataStore.java
```

Lý do còn tồn tại:

```text
AdminController, SellerController, BidderController hiện đang dùng store trực tiếp.
Nếu xóa ngay DemoDataStore, app sẽ lỗi compile rất nhiều.
```

Hiện tại `DemoDataStore` đóng vai trò cầu nối:

```text
Controller cũ
  |
  v
DemoDataStore
  |
  |-- mặc định: load từ MySQL
  |-- nếu tắt database: dùng demo data trong RAM
```

Muốn tạm tắt database:

```powershell
$env:BIDDINGAPP_USE_DATABASE="false"
```

Nó sẽ cố gắng load từ MySQL.

Nếu muốn xóa hẳn `DemoDataStore`, cần refactor controller để không gọi:

```java
DemoDataStore.getInstance()
```

mà chuyển sang service/DAO.

## 15. Cách Bật Database

Tạo database:

```sql
SOURCE D:/JavaProjects/biddingapp/database/schema.sql;
```

Nếu đã tạo schema cũ, xóa và tạo lại:

```sql
DROP DATABASE IF EXISTS duanlon;
SOURCE D:/JavaProjects/biddingapp/database/schema.sql;
```

Bật chế độ database:

```powershell
$env:BIDDINGAPP_USE_DATABASE="true"
$env:BIDDINGAPP_DB_USER="root"
$env:BIDDINGAPP_DB_PASSWORD="mat_khau_mysql"
```

Chạy socket server:

```text
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Chạy JavaFX app:

```text
src/main/java/com/biddingapp/client/view/Launcher.java
```

## 16. Thứ Tự Đọc Code Khuyến Nghị

Đọc theo thứ tự này:

```text
1. Launcher.java
2. HelloApplication.java
3. LoginController.java
4. RegisterController.java
5. SocketClient.java
6. AuctionSever.java
7. DemoDataStore.java
8. AuctionService.java
9. WalletService.java
10. OrderService.java
11. NotificationService.java
12. SellerController.java
13. AdminController.java
14. BidderController.java
15. database/schema.sql
16. database/dao/*.java
```

Không nên đọc controller trước toàn bộ, vì controller rất dài. Hãy đọc theo luồng:

```text
Đăng ký -> Đăng nhập -> Seller đăng sản phẩm -> Admin duyệt -> Bidder bid -> Kết thúc phiên -> Tạo order
```

## 17. Các Điểm Cần Cải Thiện Sau

Những phần vẫn còn là bản chuyển tiếp:

```text
DemoDataStore vẫn còn vì controller phụ thuộc nhiều.
Socket server đang giữ inventory trong RAM.
Tên package sever bị sai chính tả.
Một số chuỗi tiếng Việt trong FXML/controller bị lỗi encoding.
```

Lộ trình cải thiện:

```text
1. Chuyển AuctionSever từ inventory RAM sang đọc/ghi products/auctions/bids trong MySQL.
2. Tách controller không dùng DemoDataStore trực tiếp.
3. Xóa DemoDataStore sau khi không còn import.
4. Đổi package sever -> server nếu đủ thời gian sửa import.
```

## 18. Tóm Tắt Một Câu

Dự án chạy theo mô hình:

```text
JavaFX UI -> Controller -> Service -> DemoDataStore/DAO/MySQL -> Socket realtime -> các client cập nhật UI
```

Muốn hiểu nhanh nhất, hãy bám vào 3 luồng:

```text
REGISTER ghi users/wallets vào MySQL
POST_PRODUCT tạo sản phẩm và broadcast ADD
BID_REQUEST cập nhật giá và broadcast PRICE_UPDATE
```
