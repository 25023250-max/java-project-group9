# Bidding App Database

## 1. Tao database

Chay file schema trong MySQL:

```sql
SOURCE database/schema.sql;
```

Neu dung MySQL Workbench, mo `database/schema.sql` va bam Run.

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

## 3. Bat che do database

Mac dinh app van chay demo data de khong loi khi MySQL chua bat.

Muon dung MySQL:

```powershell
$env:BIDDINGAPP_USE_DATABASE="true"
```

Hoac them JVM option:

```powershell
-Dbiddingapp.useDatabase=true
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
