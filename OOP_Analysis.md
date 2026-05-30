# Phân Tích OOP & Design Patterns – BiddingApp

## 1. KẾ THỪA (Inheritance)

### 1.1 Cây User
```
BaseEntity (abstract)  [id, createdAt]
  └─ User (abstract)   [username, password, balance, role]
        ├─ Admin       [roleLevel]
        ├─ Seller      [storeName, rating]
        └─ Bidder      [shippingAddress]
```
File: `common/domain/account/`

Mỗi subclass gọi `super(..., Role.ADMIN)` trong constructor → bắt buộc gán đúng role.

### 1.2 Cây Item (phân loại hàng hóa)
```
BaseEntity
  └─ Item (abstract)   [name, startingPrice]
        ├─ Electronics [brand, warrantyMonths]
        ├─ Art         [artistName, creationYear]
        ├─ Vehicle     [engineType, mileage]
        └─ GeneralItem [description]
```
File: `common/domain/product/`

### 1.3 Cây DAO (database layer)
```
JdbcSupport (abstract) [dateTime(), setLongObject(), enumValue()]
  ├─ UserDao
  ├─ ProductDao
  ├─ AuctionModelDao
  ├─ BidDao
  ├─ WalletDao
  └─ ... (11 DAO tổng)
```
File: `database/dao/`

### 1.4 BaseEntity – gốc chung
```java
public abstract class BaseEntity {
    private int id;
    private LocalDateTime createdAt;
    public BaseEntity() {
        this.createdAt = LocalDateTime.now(); // tự set thời gian tạo
    }
}
```

---

## 2. ĐA HÌNH (Polymorphism)

### 2.1 Abstract Method – Runtime Polymorphism
```java
// Item.java
public abstract String getCategory();
public abstract void displayInfo();

// Electronics.java
@Override public String getCategory() { return "Do dien tu"; }

// Art.java
@Override public String getCategory() { return "Tac pham nghe thuat"; }

// Vehicle.java
@Override public String getCategory() { return "Phuong tien giao thong"; }
```
Viết `Item item = new Electronics(...)` rồi gọi `item.getCategory()` → Java chọn đúng phương thức tại runtime.

### 2.2 Factory + Polymorphism trong DomainMapper
```java
public static Item toDomainItem(Product product, Auction auction, String categoryName) {
    String normalized = categoryName.toLowerCase();
    if (normalized.contains("nghe") || normalized.contains("art"))
        return new Art(product.getName(), startPrice, "Chua cap nhat", year);
    if (normalized.contains("dien") || normalized.contains("laptop"))
        return new Electronics(product.getName(), startPrice, condition, 12);
    if (normalized.contains("xe") || normalized.contains("vehicle"))
        return new Vehicle(product.getName(), startPrice, condition, 0);
    return new GeneralItem(product.getName(), startPrice, category);
}
```
Người gọi chỉ nhận `Item` – không biết subtype cụ thể.

### 2.3 Wildcard Generic – Parametric Polymorphism
```java
// ModernUI.java – nhận bất kỳ Enum nào
public static String statusText(Enum<?> status) {
    return switch (status.name()) {
        case "ACTIVE" -> "Đang đấu giá";
        case "ENDED"  -> "Đã kết thúc";
        // ...
        default -> status.name();
    };
}
// Dùng cho AuctionStatus, PaymentStatus, ShippingStatus, Role...
```

### 2.4 Comparable – Polymorphism với PriorityQueue
```java
// AutoBiddingEngine.java
public static class AutoBidConfig implements Comparable<AutoBidConfig> {
    public long registeredAt; // ai đăng ký trước, ưu tiên trước

    @Override
    public int compareTo(AutoBidConfig other) {
        return Long.compare(this.registeredAt, other.registeredAt);
    }
}
// PriorityQueue<AutoBidConfig> tự sắp xếp bot theo thứ tự
```

### 2.5 Generic Lambda – Column Builder
```java
// ModernUI.java
public static <T> TableColumn<T, String> column(String title, int width, Function<T, String> mapper) {
    TableColumn<T, String> col = new TableColumn<>(title);
    col.setCellValueFactory(data -> new ReadOnlyStringWrapper(mapper.apply(data.getValue())));
    return col;
}
// Dùng:
ModernUI.column("Giá", 140, a -> ModernUI.money(a.getCurrentPrice()))
ModernUI.column("Người bán", 150, a -> userName(product(a).getSellerId()))
```

---

## 3. DESIGN PATTERNS

### 3.1 Singleton Pattern ★★★
```java
// DemoDataStore.java – Eager Singleton (thread-safe)
public final class DemoDataStore {
    private static final DemoDataStore INSTANCE = new DemoDataStore();
    private DemoDataStore() {
        if (!loadFromDatabase()) seed(); // auto fallback
    }
    public static DemoDataStore getInstance() { return INSTANCE; }
}

// DatabaseStore.java – cùng pattern
public final class DatabaseStore {
    private static final DatabaseStore INSTANCE = new DatabaseStore();
}
```
3 Controller (Admin/Seller/Bidder) dùng chung một kho dữ liệu duy nhất.

### 3.2 Factory Method Pattern ★★★
```java
// DomainMapper.java – final class, toàn static
public final class DomainMapper {
    private DomainMapper() {} // không tạo được instance

    public static Item toDomainItem(Product p, Auction a, String cat) { ... }
    public static User toDomainAccount(User user, long balance) {
        if (user.getRole() == Role.ADMIN)  return new Admin(...);
        if (user.getRole() == Role.SELLER) return new Seller(...);
        return new Bidder(...);
    }
}
```

### 3.3 Observer / Broadcast Pattern ★★★
```java
// AuctionSever.java – server push realtime
private static final Set<PrintWriter> clientWriters =
    Collections.synchronizedSet(new HashSet<>());

private static void broadcast(String message) {
    synchronized (clientWriters) {
        for (PrintWriter writer : clientWriters) {
            writer.println(message); // push đến tất cả client
        }
    }
}

// Khi có bid mới:
broadcast("PRICE_UPDATE;" + product.name + ";" + bidAmount + ";" + bidder);
// Khi phiên kết thúc:
broadcast("AUCTION_FINISH;" + product.name + ";" + winner + ";" + price);
// Khi admin duyệt:
broadcast("APPROVED;" + productName);
```

### 3.4 Template Method Pattern ★★
```java
// JdbcSupport.java – abstract class định nghĩa khung
abstract class JdbcSupport {
    protected LocalDateTime dateTime(ResultSet rs, String col) throws SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toLocalDateTime();
    }
    protected void setDateTime(PreparedStatement st, int idx, LocalDateTime val) { ... }
    protected void setLongObject(PreparedStatement st, int idx, Long val) { ... }
    protected <T extends Enum<T>> T enumValue(Class<T> type, String val) {
        return Enum.valueOf(type, val);
    }
}
// Mỗi DAO chỉ viết SQL riêng, tái dùng helper từ JdbcSupport
class UserDao extends JdbcSupport { ... }
class ProductDao extends JdbcSupport { ... }
```

### 3.5 Facade Pattern ★★
```java
// DatabaseStore.java – một điểm truy cập cho 10 DAO
public final class DatabaseStore {
    private final UserDao users = new UserDao();
    private final ProductDao products = new ProductDao();
    private final AuctionModelDao auctions = new AuctionModelDao();
    // ...10 DAO

    public UserDao users() { return users; }
    public ProductDao products() { return products; }
    // Không cần new DAO ở bất kỳ đâu ngoài class này
}
// Dùng: DatabaseStore.getInstance().users().findAll()
```

### 3.6 Utility / Static Factory Class ★★
```java
// ModernUI.java
public final class ModernUI {
    private ModernUI() {} // không tạo instance

    public static Button primaryButton(String text) { ... }
    public static Button secondaryButton(String text) { ... }
    public static VBox statCard(String icon, String title, String value, ...) { ... }
    public static VBox sidebar(String title, String user, String role, Button... btns) { ... }
    public static VBox section(String title, Node content) { ... }
    public static VBox page(String title, String subtitle, Node content) { ... }
}
// Tập trung UI factory → đồng nhất giao diện toàn app
```

---

## 4. CƠ CHẾ ĐẶC TRƯNG HỆ THỐNG ĐẤU GIÁ

### 4.1 Anti-Sniping (Chống giật phút cuối) ★★★★
```java
// BiddingService.java (server service layer)
long secondsLeft = ChronoUnit.SECONDS.between(LocalDateTime.now(), auction.getEndTime());
if (secondsLeft <= 20) {
    auction.setEndTime(auction.getEndTime().plusSeconds(60));
    System.out.println("Anti-sniping: Gia han 60s cho Auction " + auctionId);
}

// AuctionSever.java (socket layer) – bảo vệ thêm lần 2
private static final int ANTI_SNIPING_THRESHOLD_SECONDS = 10;
private static final int ANTI_SNIPING_EXTENSION_SECONDS = 60;

private boolean maybeExtendAuction(ServerProduct target, long bidAmount) {
    if (target.remainingSeconds > 0 && target.remainingSeconds <= ANTI_SNIPING_THRESHOLD_SECONDS) {
        target.remainingSeconds += ANTI_SNIPING_EXTENSION_SECONDS;
        return true; // đã gia hạn
    }
    return false;
}
```
Khi còn ≤ 10 giây mà có người bid → tự động thêm 60 giây. Ngăn chiến thuật chờ giây cuối rồi bid.

### 4.2 Auto-Bidding Engine ★★★★
```java
// AutoBiddingEngine.java – Bot dùng PriorityQueue
PriorityQueue<AutoBidConfig> botQueue = new PriorityQueue<>();
// compareTo: ai đăng ký trước (registeredAt nhỏ hơn) → ưu tiên bid trước

// AuctionSever.java – chọn bot tốt nhất
private AutoBidCandidate bestAutoBidCandidate(String product, String leader, long next) {
    Map<String, Long> limits = autoBidLimits.get(product.toLowerCase());
    String bestBidder = null;
    long bestMax = -1;
    for (Map.Entry<String, Long> e : limits.entrySet()) {
        String candidate = e.getKey();
        long limit = e.getValue();
        if (candidate.equalsIgnoreCase(leader)) continue; // bỏ qua người đang dẫn đầu
        if (limit >= next && userBalances.get(candidate) >= next && limit > bestMax) {
            bestBidder = candidate;
            bestMax = limit;
        }
    }
    return bestBidder == null ? null : new AutoBidCandidate(bestBidder, bestMax);
}

// Vòng lặp auto-bid
private void runAutoBids(ServerProduct target) {
    int guard = 0;
    while (guard++ < 50 && target.remainingSeconds > 0) {
        AutoBidCandidate c = bestAutoBidCandidate(target.name, leader, nextPrice);
        if (c == null) return;
        BidResult r = placeServerBid(target, c.bidder, nextPrice, time, true);
        if (!r.success || r.ended) return;
    }
}
```

### 4.3 ReentrantLock per Auction (Thread Safety) ★★★
```java
// BiddingService.java
private final ConcurrentHashMap<Integer, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();

private ReentrantLock getLock(int auctionId) {
    return auctionLocks.computeIfAbsent(auctionId, k -> new ReentrantLock());
}

public boolean placeBid(int userId, int auctionId, double amount) throws Exception {
    ReentrantLock lock = getLock(auctionId);
    lock.lock();
    try {
        // Thao tác DB an toàn – chỉ 1 thread vào 1 lúc cho mỗi phiên
        Auction auction = auctionDAO.getAuctionById(auctionId);
        // ... validate và update
    } finally {
        lock.unlock(); // luôn mở khóa dù có exception
    }
    // Broadcast socket NGOÀI khóa – không block thread khác
    biddingController.broadcastNewBid(auctionId, msg);
    autoBiddingEngine.triggerAutoBidding(auctionId, amount, userId);
}
```
Phiên A và B song song được, nhưng không ai race condition trong cùng một phiên.

### 4.4 State Machine – Vòng đời Auction ★★★
```
DRAFT
  → PENDING_APPROVAL  (seller submit)
  → APPROVED          (admin duyệt, chưa đến giờ)
  → ACTIVE            (đang đấu giá – timer chạy)
  → ENDED             (hết giờ, chưa xác định winner)
  → AWAITING_PAYMENT  (có winner, chờ thanh toán)
  → COMPLETED         (buyer xác nhận nhận hàng)
  → CANCELLED         (admin/buyer hủy)
  → REJECTED          (admin từ chối)
  → DISPUTED          (tranh chấp)
```
```java
// AuctionService.java – tự động chuyển trạng thái mỗi giây
public synchronized void refreshAuctionStatuses() {
    LocalDateTime now = LocalDateTime.now();
    for (Auction auction : store.auctions()) {
        if (auction.getStatus() == APPROVED && !now.isBefore(auction.getStartTime()))
            auction.setStatus(ACTIVE); // auto start
        if (auction.getStatus() == ACTIVE && !now.isBefore(auction.getEndTime()))
            finishAuction(auction); // auto end
    }
}
```

### 4.5 Wallet Hold System ★★★
```java
// WalletService.java – 3 bước xử lý tài chính
public void holdBid(String userId, long amount, ...) {
    // Chỉ kiểm tra đủ số dư, không trừ tiền ngay
    if (wallet.getBalance() < amount) throw new IllegalArgumentException("So du khong du");
}

public void releaseHold(String userId, long amount, ...) {
    // Hoàn tiền khi người bid bị vượt giá
    wallet.setBalance(wallet.getBalance() + amount);
}

public void capturePayment(String userId, long amount, ...) {
    // Trừ tiền thật khi buyer thanh toán sau khi thắng
    wallet.setBalance(wallet.getBalance() - amount);
    wallet.setTotalSpent(wallet.getTotalSpent() + amount);
}
```

### 4.6 Socket Protocol Text-Based ★★★
```java
// AuctionSever.java
switch (command) {
    case "USER"         -> identify(parts[1]);
    case "REGISTER"     -> handleRegister(parts);
    case "POST_PRODUCT" -> handlePostProduct(parts, time);
    case "BID_REQUEST"  -> handleBidRequest(parts, time);
    case "AUTO_BID"     -> handleAutoBid(parts);
    case "APPROVE"      -> handleApprove(parts);
    case "REJECT"       -> handleReject(parts);
    case "DEPOSIT_REQUEST" -> handleDeposit(parts);
    case "RELOAD"       -> sendAllProductsToThisClient();
    default -> out.println("ERROR;Lenh khong hop le: " + command);
}
// ClientHandler extends Thread – mỗi client chạy thread riêng
```

### 4.7 Dual-mode: Demo ↔ MySQL ★★
```java
// DemoDataStore.java
private DemoDataStore() {
    if (!loadFromDatabase()) {
        seed(); // Không có MySQL → tự seed dữ liệu mẫu
    }
}

private boolean loadFromDatabase() {
    if (!DatabaseSettings.isEnabled()) return false;
    try {
        DatabaseStore db = DatabaseStore.getInstance();
        users.setAll(db.users().findAll());
        auctions.setAll(db.auctions().findAll());
        // ...
        return true;
    } catch (RuntimeException e) {
        System.err.println("[DB] Fallback sang demo data: " + e.getMessage());
        return false;
    }
}
```

### 4.8 Chống Spam Bid ★★
```java
// AuctionService.placeBid()
boolean spamBid = store.bids().stream()
    .filter(b -> b.getBidderId().equals(bidderId) && b.getAuctionId().equals(auctionId))
    .anyMatch(b -> Duration.between(b.getCreatedAt(), LocalDateTime.now()).getSeconds() < 3);
if (spamBid)
    throw new IllegalArgumentException("Ban dang bid qua nhanh, vui long doi vai giay.");
```
Rate-limiting đơn giản: bid cùng phiên phải cách nhau ít nhất 3 giây.

### 4.9 Base64 Image Embedding qua Socket ★★
```java
// ModernUI.java
private static Image embeddedImage(String source, double width, double height) {
    if (!source.startsWith("image-data:")) return null;
    byte[] bytes = Base64.getDecoder().decode(source.substring(mimeEnd + 1));
    return new Image(new ByteArrayInputStream(bytes), width, height, true, true);
}
```
Ảnh sản phẩm encode Base64 → truyền qua socket text → decode phía client. Không cần file server riêng.

### 4.10 findOrCreate Pattern ★★
```java
// DemoDataStore.java
private User findOrCreateUserByName(String name, DomainEnums.Role role) {
    return users.stream()
        .filter(u -> u.getFullName().equalsIgnoreCase(name))
        .findFirst()
        .orElseGet(() -> {
            User user = new User(...);
            users.add(user);
            Wallet wallet = new Wallet(...);
            wallets.add(wallet);
            persistUser(user);
            persistWallet(wallet);
            return user;
        });
}
```
Khi server nhận tên người dùng mới từ socket → tự tạo User + Wallet, không báo lỗi.

---

## 5. ENUM DESIGN

```java
// DomainEnums.java – namespace enum, không tạo instance được
public final class DomainEnums {
    private DomainEnums() {}

    public enum Role            { SELLER, BIDDER, ADMIN }
    public enum UserStatus      { ACTIVE, LOCKED, WARNED }
    public enum ProductStatus   { DRAFT, PENDING_APPROVAL, APPROVED, ACTIVE, ENDED, SOLD, UNSOLD, CANCELLED, REJECTED, DISPUTED }
    public enum AuctionStatus   { DRAFT, PENDING_APPROVAL, APPROVED, ACTIVE, ENDED, AWAITING_PAYMENT, COMPLETED, CANCELLED, REJECTED, DISPUTED }
    public enum PaymentStatus   { UNPAID, HELD, PAID, REFUNDED }
    public enum ShippingStatus  { WAITING, PREPARING, SHIPPING, DELIVERED, RECEIVED }
    public enum OrderStatus     { AWAITING_PAYMENT, PAID, SHIPPING, DELIVERED, COMPLETED, CANCELLED, DISPUTED }
    public enum WalletTransactionType { DEPOSIT, WITHDRAW, BID_HOLD, OUTBID_REFUND, WIN_PAYMENT, ORDER_REFUND, ADMIN_ADJUST }
    public enum NotificationType { PRODUCT, BID, AUCTION, PAYMENT, SHIPPING, REPORT, SYSTEM }
    public enum ReportStatus    { PENDING, PROCESSING, RESOLVED, REJECTED }
}
```
10 enum trong 1 file → dễ import, tránh import rải rác.

---

## 6. KIẾN TRÚC TỔNG THỂ

```
┌──────────────────────────────────────────────────────────┐
│                    CLIENT (JavaFX)                        │
│  AdminController  │  SellerController  │  BidderController│
│                   └──── ModernUI (Utility) ──────────────│
│                         SocketClient                      │
└────────────────────┬─────────────────────────────────────┘
                     │ TCP Socket (text protocol)
┌────────────────────┴─────────────────────────────────────┐
│                    SERVER                                  │
│  AuctionSever (main)                                       │
│    └── ClientHandler (Thread per client)                   │
│          ├── BiddingService (ReentrantLock per auction)    │
│          ├── AutoBiddingEngine (PriorityQueue)             │
│          └── AuctionExpiryTask (ScheduledExecutorService) │
└────────────────────┬─────────────────────────────────────┘
                     │
┌────────────────────┴─────────────────────────────────────┐
│                DATA LAYER                                  │
│  DemoDataStore (Singleton)  ←→  DatabaseStore (Singleton) │
│  ObservableList<*>               JdbcSupport               │
│                                  11x DAO (MySQL JDBC)      │
└──────────────────────────────────────────────────────────┘
```

---

## 7. BẢNG TỔNG KẾT

| Chủ đề | Số lượng | Chi tiết |
|--------|----------|----------|
| Lớp kế thừa | 3 cây | User, Item, JdbcSupport→DAO |
| Đa hình | 5 loại | Abstract override, Factory, Wildcard generic, Comparable, Generic lambda |
| Design Patterns | 6 pattern | Singleton, Factory, Observer, Template Method, Facade, Utility |
| Cơ chế đấu giá | 10 cơ chế | Anti-sniping, Auto-bid, ReentrantLock, State Machine, Wallet Hold, Dual-mode, Spam guard, Base64 image, FindOrCreate, Socket protocol |
| Enum domain | 10 enum | Tất cả trong DomainEnums.java |
| Layer | 3 tầng | Client (JavaFX) → Server (Socket) → Data (MySQL/Demo) |
