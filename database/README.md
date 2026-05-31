# Bidding App Database

## 1. Tao database

Chay file schema trong MySQL:

```sql
SOURCE database/schema.sql;
```

Neu dung MySQL Workbench, mo `database/schema.sql` va bam Run.

Neu database da ton tai, chay cac migration theo thu tu. Migration `001` giu
tuong thich voi anh Base64 cu; migration `002` them cot `image_url` cho upload
anh moi:

```sql
SOURCE D:/JavaProjects/biddingapp/database/migrations/001_expand_product_image.sql;
SOURCE D:/JavaProjects/biddingapp/database/migrations/002_add_product_image_url.sql;
```

Neu ban da tao database bang ban schema cu truoc do, cach nhanh nhat khi dang dev la xoa va tao lai:

```sql
DROP DATABASE IF EXISTS duanlon;
SOURCE D:/JavaProjects/biddingapp/database/schema.sql;
```

## 2. Cau hinh ket noi

Mac dinh app ket noi toi:

```text
jdbc:mysql://localhost:3306/duanlon
user: root
password: rong
```

Co the doi bang environment variables:

```powershell
$env:BIDDINGAPP_DB_URL="jdbc:mysql://localhost:3306/duanlon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Bangkok"
$env:BIDDINGAPP_DB_USER="root"
$env:BIDDINGAPP_DB_PASSWORD="mat_khau_mysql"
```

Hoac bang JVM system properties:

```powershell
-Dbiddingapp.db.url="jdbc:mysql://localhost:3306/duanlon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Bangkok"
-Dbiddingapp.db.user="root"
-Dbiddingapp.db.password="mat_khau_mysql"
```

Neu chay `AuctionServer` tu IntelliJ, them vao:

```text
Run > Edit Configurations > AuctionServer > VM options
```

Vi du:

```text
-Dbiddingapp.db.password=mat_khau_mysql
```

Server se kiem tra ket noi MySQL ngay khi khoi dong. Neu sai mat khau hoac chua
chay schema, server dung lai va in nguyen nhan trong console.

## 3. Che do database

`AuctionServer` yeu cau MySQL/MariaDB dang chay. Server la noi duy nhat ghi
san pham, phien dau gia, bid, order va giao dich vi.

## 4. Kiem tra tai khoan moi dang ky

Truoc khi dang ky tu JavaFX, can chay socket server:

```text
src/main/java/com/biddingapp/server/AuctionServer.java
```

Server se nhan JSON `REGISTER` va ghi tai khoan vao MySQL.

Sau khi dang ky tu man hinh Register, kiem tra trong MySQL:

```sql
USE duanlon;
SELECT id, username, full_name, email, password, role, status
FROM users
ORDER BY created_at DESC;
```

Bang `wallets` cung se co vi moi cho user vua dang ky:

```sql
SELECT *
FROM wallets
ORDER BY created_at DESC;
```

## 5. Dang nhap bang tai khoan MySQL

Client gui JSON `LOGIN` cho socket server. Server chi tra JSON `LOGIN_SUCCESS`
khi username, password va trang thai tai khoan trong bang `users` hop le.

Tai khoan moi duoc luu voi mat khau PBKDF2, khong luu plain text. Ba tai khoan
seed cu (`admin`, `seller`, `bidder`) van dung mat khau `123`; server se tu
dong nang cap sang PBKDF2 sau lan dang nhap thanh cong dau tien.

## 6. Kiem tra luu phien dau gia sau khi restart server

Server realtime ghi san pham, phien dau gia, bid, ket qua phien va giao dich vi
vao MySQL. Khi server khoi dong lai, cache realtime duoc nap lai tu cac
bang `products`, `auctions`, `bids` va `wallets`.

Voi XAMPP, bat module `MySQL`, sau do:

1. Dang nhap bang tai khoan seller va dang mot san pham.
2. Dang nhap admin va duyet san pham.
3. Dang nhap bidder va dat gia.
4. Tat `AuctionServer`, sau do chay lai.
5. Dang nhap lai client va bam reload.

Kiem tra truc tiep trong phpMyAdmin:

```sql
USE duanlon;

SELECT id, product_id, current_price, status, leading_bidder_id, end_time
FROM auctions
ORDER BY created_at DESC;

SELECT auction_id, bidder_id, amount, created_at
FROM bids
ORDER BY created_at DESC;
```

## 7. Upload anh va socket JSON

Anh moi duoc upload dang file nhi phan toi HTTP server noi bo tai port `1235`.
File nam trong thu muc `uploads/` tren may chay `AuctionServer`; MySQL chi luu
URL trong `products.image_url`.

Socket port `1234` dung JSON theo tung dong va dinh danh nghiep vu bang
`auctionId`, `productId`, `orderId`, khong dung ten san pham lam khoa.
