# Bidding App Database

## 1. Tao database

Chay file schema trong MySQL:

```sql
SOURCE database/schema.sql;
```

Neu dung MySQL Workbench, mo `database/schema.sql` va bam Run.

Neu database da ton tai, chay migration de nang cot `products.image` len
`MEDIUMTEXT`. Anh san pham duoc luu theo dang Base64 nen khong vua voi
`VARCHAR(500)` cua schema cu:

```sql
SOURCE D:/JavaProjects/biddingapp/database/migrations/001_expand_product_image.sql;
```

Neu ban da tao database bang ban schema cu truoc do, cach nhanh nhat khi dang dev la xoa va tao lai:

```sql
DROP DATABASE IF EXISTS biddingapp;
SOURCE D:/JavaProjects/biddingapp/database/schema.sql;
```

## 2. Cau hinh ket noi

Mac dinh app ket noi toi:

```text
jdbc:mysql://localhost:3306/biddingapp
user: root
password: rong
```

Co the doi bang environment variables:

```powershell
$env:BIDDINGAPP_DB_URL="jdbc:mysql://localhost:3306/biddingapp?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Bangkok"
$env:BIDDINGAPP_DB_USER="root"
$env:BIDDINGAPP_DB_PASSWORD="mat_khau_mysql"
```

Hoac bang JVM system properties:

```powershell
-Dbiddingapp.db.url="jdbc:mysql://localhost:3306/biddingapp?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Bangkok"
-Dbiddingapp.db.user="root"
-Dbiddingapp.db.password="mat_khau_mysql"
```

## 3. Che do database

Mac dinh app dung MySQL de tai khoan moi dang ky co the su dung dung vi va du
lieu cua chinh no.

Muon tam chay demo data trong RAM:

```powershell
$env:BIDDINGAPP_USE_DATABASE="false"
```

Hoac them JVM option:

```powershell
-Dbiddingapp.useDatabase=false
```

## 4. Kiem tra tai khoan moi dang ky

Truoc khi dang ky tu JavaFX, can chay socket server:

```text
src/main/java/com/biddingapp/sever/AuctionSever.java
```

Server se nhan lenh `REGISTER;username;password;fullName;email;role` va ghi vao MySQL.

Sau khi dang ky tu man hinh Register, kiem tra trong MySQL:

```sql
USE biddingapp;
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

Client gui `LOGIN;username;password` cho socket server. Server chi tra
`LOGIN_SUCCESS;userId;username;role` khi username, password va trang thai tai
khoan trong bang `users` hop le.

Tai khoan moi duoc luu voi mat khau PBKDF2, khong luu plain text. Ba tai khoan
seed cu (`admin`, `seller`, `bidder`) van dung mat khau `123`; server se tu
dong nang cap sang PBKDF2 sau lan dang nhap thanh cong dau tien.
