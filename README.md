# Bidding App - JavaFX Auction System

## 1. Mo ta bai toan va pham vi he thong

Du an xay dung he thong dau gia truc tuyen theo mo hinh client/server. Nguoi ban co the dang san pham len dau gia, admin duyet hoac tu choi san pham, nguoi mua tham gia dat gia, su dung auto-bid, thanh toan don hang sau khi thang dau gia va theo doi lich su vi.

Pham vi he thong gom:

- Ung dung desktop JavaFX cho Admin, Seller va Bidder.
- Server TCP Socket xu ly dang nhap, dang ky, dau gia realtime, vi tien va don hang.
- Luu tru du lieu bang MySQL.
- Upload/luu anh san pham thong qua HTTP image server noi bo cua ung dung.
- Build ra file `.jar` rieng cho server va client de chay tren cac may khac nhau.

## 2. Cong nghe su dung, moi truong chay va yeu cau cai dat

Cong nghe chinh:

- Java 21
- JavaFX 21
- Maven Wrapper
- MySQL 8.x
- TCP Socket
- HTTP server noi bo cho upload/serve anh san pham
- Jackson Databind
- MySQL Connector/J
- JUnit 5
- H2 Database cho test

Moi truong chay:

- Windows PowerShell hoac terminal tuong duong.
- May server can cai Java va MySQL.
- May client can cai Java.
- Cac may client phai ket noi duoc toi IP may server va port `1234`.

Yeu cau cai dat:

1. Cai JDK 21 hoac moi hon.
2. Cai MySQL va tao database bang file `database/schema.sql`.
3. Dam bao port `1234` va `1235` tren may server khong bi firewall chan.
4. Neu dung Maven Wrapper, can cau hinh `JAVA_HOME`.

Kiem tra Java:

```powershell
java -version
```

Build project:

```powershell
.\mvnw.cmd clean package
```

Neu PowerShell bao loi `JAVA_HOME not found`, co the set tam trong terminal:

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-25.0.2'
.\mvnw.cmd clean package
```

## 3. Cau truc thu muc va module chinh

```text
java-project-group9/
|-- database/
|   |-- schema.sql
|   `-- migrations/
|-- docs/
|-- src/
|   |-- main/
|   |   |-- java/com/biddingapp/
|   |   |   |-- client/       # JavaFX client, controller, state, UI helper
|   |   |   |-- common/       # Cau hinh mang, socket message, security, domain
|   |   |   |-- database/     # Ket noi DB va DAO
|   |   |   |-- model/        # Entity/model dung chung
|   |   |   |-- server/       # AuctionServer, ImageHttpServer, server logic
|   |   |   `-- service/      # Auction, wallet, order, notification service
|   |   `-- resources/
|   `-- test/java/            # Unit test JUnit 5
|-- jars/
|   |-- biddingapp-client.jar
|   `-- biddingapp-server.jar
|-- target/                  # Thu muc Maven build, khong day len GitHub
|-- pom.xml
|-- mvnw
`-- mvnw.cmd
```

Module chinh:

- `com.biddingapp.server.AuctionServer`: server dau gia TCP Socket.
- `com.biddingapp.server.ImageHttpServer`: server HTTP cho upload va truy cap anh.
- `com.biddingapp.client.SocketClient`: client socket nhan/gui message realtime.
- `com.biddingapp.client.controller`: controller cho Admin, Seller, Bidder, Login, Register.
- `com.biddingapp.client.state.ClientStateStore`: state phia client.
- `com.biddingapp.database.dao`: cac DAO lam viec voi MySQL.
- `com.biddingapp.service`: logic nghiep vu dau gia, don hang, vi tien, thong bao.

## 4. Vi tri cac file `.jar`

Sau khi build thanh cong, cac file `.jar` nam tai:

```text
jars/biddingapp-server.jar
jars/biddingapp-client.jar
```

Trong repository hien tai, 2 file nay da duoc dua len GitHub de co the tai ve va chay tren may khac.

## 5. Huong dan chay Server/Client

Server se chay tren may chinh co IP:

```text
26.52.25.220
```

Port server dau gia:

```text
1234
```

Port image server:

```text
1235
```

### Buoc 1: Chuan bi database tren may server

Mo MySQL va chay file:

```text
database/schema.sql
```

Mac dinh ung dung ket noi toi:

```text
jdbc:mysql://localhost:3306/duanlon
user: root
password: rong
```

Neu MySQL root co mat khau, truyen them bien VM khi chay server:

```powershell
java "-Dbiddingapp.db.password=MAT_KHAU_MYSQL" -jar .\jars\biddingapp-server.jar
```

### Buoc 2: Chay server tren may chinh

Dung terminal tai thu muc goc du an:

```powershell
java -jar .\jars\biddingapp-server.jar
```

Neu MySQL co mat khau:

```powershell
java "-Dbiddingapp.db.password=MAT_KHAU_MYSQL" -jar .\jars\biddingapp-server.jar
```

Khi server chay dung, terminal se hien server dang lang nghe port `1234`.

### Buoc 3: Chay client tren may khac

Tren may client, mo terminal tai thu muc chua project hoac chua file jar, chay:

```powershell
java "-Dbiddingapp.server.host=26.52.25.220" "-Dbiddingapp.server.port=1234" -jar .\jars\biddingapp-client.jar
```

Neu chi copy file `biddingapp-client.jar` ra ngoai thu muc `jars`, chay:

```powershell
java "-Dbiddingapp.server.host=26.52.25.220" "-Dbiddingapp.server.port=1234" -jar .\biddingapp-client.jar
```

Luu y:

- `-Dbiddingapp.server.host=26.52.25.220` phai dat truoc `-jar`.
- Neu client bao `Connection refused`, can kiem tra server da chay chua, IP co dung khong va firewall co chan port `1234` khong.

Kiem tra ket noi tu may client:

```powershell
Test-NetConnection 26.52.25.220 -Port 1234
```

## 6. Danh sach chuc nang da hoan thanh

### Nguoi dung

- Dang ky / Dang nhap.
- Phan quyen tai khoan Admin, Seller, Bidder.
- Ma hoa mat khau bang PBKDF2.
- Quan ly trang thai tai khoan.
- Nap so du tai khoan.
- Rut so du tai khoan.
- Xem vi tien va lich su giao dich vi.

### San pham va dau gia

- Dang san pham len dau gia.
- Ho tro nhom san pham/domain: Electronics, Art, Vehicle.
- Xem danh sach phien dau gia dang cho duyet, dang dien ra, da ket thuc.
- Xem chi tiet phien dau gia: gia hien tai, thoi gian con lai, nguoi dang dan dau, lich su bid.
- Dat gia thu cong.
- Dat gia tu dong auto-bid theo muc toi da.
- Cap nhat gia, thoi gian va lich su bid realtime qua socket.
- Seller xem danh sach san pham da dang.
- Bidder xem lich su gia thau va danh sach don thang dau gia.

### Thanh toan va thong bao

- Tao don hang sau khi phien dau gia ket thuc co nguoi thang.
- Xu ly thanh toan sau khi thang dau gia.
- Cap nhat vi nguoi mua va nguoi ban khi thanh toan.
- Hoan tien khi huy don hang da thanh toan.
- Cap nhat lich su giao dich vi khi nap, rut, thanh toan va hoan tien.
- He thong thong bao trong app cho dau gia, bid, thanh toan, giao hang va he thong.

### Quan tri Admin

- Dashboard thong ke nguoi dung, phien dau gia, doanh thu.
- Duyet / Tu choi san pham cho dau gia.
- Quan ly phien dau gia.
- Quan ly nguoi dung.
- Khoa / mo khoa tai khoan.
- Theo doi thong ke va lich su bid realtime.

### Tinh nang nang cao

- Auto-bidding: dat gia tu dong theo max bid va buoc gia.
- Anti-sniping: tu dong gia han thoi gian khi co bid vao cuoi phien. Trong code hien tai nguong la `10` giay cuoi va gia han them `60` giay.
- Bieu do lich su gia realtime bang JavaFX `LineChart`.
- Realtime update qua TCP Socket.
- Xu ly canh tranh bid voi `ReentrantLock` theo tung phien trong service dau gia.
- Luu tru va khoi phuc trang thai dau gia tu MySQL.
- Unit test bang JUnit 5 va H2.

### Kien truc va pattern

- Client/Server qua TCP Socket.
- Message socket ho tro dang JSON thong qua `SocketMessage`.
- DAO layer cho MySQL.
- Service layer cho nghiep vu dau gia, vi tien, don hang, thong bao.
- Cac pattern/domain design duoc ap dung trong code: Singleton-style state store, Factory/domain mapper, Observer-style realtime UI update, Strategy-style auto-bid/proxy bid logic.

### Ghi chu ve mot so muc chua cau hinh trong repository hien tai

Trong source hien tai chua thay cau hinh/chua co dependency cho cac muc sau:

- GitHub Actions CI/CD.
- Mockito.
- HikariCP connection pool.
- Cloudinary.
- UDP Broadcast tu phat hien server trong LAN.

Neu can dua cac muc nay vao bao cao nhu tinh nang hoan thanh, can bo sung code/cau hinh tuong ung truoc khi nop.

## 7. Link bao cao PDF va video demo

- Bao cao PDF:
- Video demo:
