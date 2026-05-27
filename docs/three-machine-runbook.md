# Chay dau gia tren 3 may trong LAN

## Phuong an hien tai

May 1 chay `AuctionServer` va lam nguon realtime cho phien dau gia. May admin, seller, bidder deu ket noi ve IP LAN cua may 1 qua port `1234`.

Client doc cau hinh theo thu tu:

1. JVM property `biddingapp.server.host`, `biddingapp.server.port`
2. Bien moi truong `BIDDINGAPP_SERVER_HOST`, `BIDDINGAPP_SERVER_PORT`
3. Mac dinh `localhost:1234`

## May 1: server

Lay IP LAN:

```powershell
ipconfig
```

Ghi lai `IPv4 Address`, vi du `192.168.1.25`.

Chay server tu IDE bang class:

```text
com.biddingapp.sever.AuctionServer
```

Hoac chay bang JVM property neu doi port:

```powershell
$env:BIDDINGAPP_SERVER_PORT="1234"
```

Mo firewall cho port `1234` neu may khac khong ket noi duoc.

## May admin, seller, bidder

Set IP server truoc khi chay app:

```powershell
$env:BIDDINGAPP_SERVER_HOST="192.168.1.25"
$env:BIDDINGAPP_SERVER_PORT="1234"
.\mvnw.cmd javafx:run
```

Co the dung JVM property thay cho env khi chay tu IDE hoac cau hinh run configuration:

```text
-Dbiddingapp.server.host=192.168.1.25 -Dbiddingapp.server.port=1234
```

## Kiem tra ket noi

Tu may seller/bidder/admin:

```powershell
Test-NetConnection 192.168.1.25 -Port 1234
```

Phai thay:

```text
TcpTestSucceeded : True
```

Console server phai in:

```text
[SERVER] New client: /192.168.x.x
[USER] seller
[CMD] seller: POST_PRODUCT;...
```

## Thu tu demo

1. May 1 chay server.
2. May admin chay app, dang nhap `admin`.
3. May seller chay app, dang nhap ten co chu `seller`, dang san pham.
4. Admin vao man hinh duyet, chon san pham va bam duyet.
5. May bidder dang nhap user bat ky khong phai admin/seller, dat gia.
6. Doi het gio de server broadcast winner.

## Gioi han con lai

Anh san pham hien van la duong dan local cua may seller, may khac co the khong xem duoc anh. De chay that su on dinh, can upload anh len server hoac dung URL anh chung.

Protocol hien van dung ten san pham lam khoa. Neu hai san pham trung ten, approve/bid/reject co the nham. Ban nen nang cap tiep sang `auctionId`/`productId` va JSON message neu tiep tuc phat trien.
