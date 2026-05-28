package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.model.AdminLog;
import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;
import com.biddingapp.model.Order;
import com.biddingapp.model.Report;
import com.biddingapp.model.Review;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class DemoDataStore {
    private static final DemoDataStore INSTANCE = new DemoDataStore();

    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<Category> categories = FXCollections.observableArrayList();
    private final ObservableList<com.biddingapp.model.Product> products = FXCollections.observableArrayList();
    private final ObservableList<Auction> auctions = FXCollections.observableArrayList();
    private final ObservableList<Bid> bids = FXCollections.observableArrayList();
    private final ObservableList<Wallet> wallets = FXCollections.observableArrayList();
    private final ObservableList<WalletTransaction> walletTransactions = FXCollections.observableArrayList();
    private final ObservableList<Order> orders = FXCollections.observableArrayList();
    private final ObservableList<Notification> notifications = FXCollections.observableArrayList();
    private final ObservableList<Report> reports = FXCollections.observableArrayList();
    private final ObservableList<Review> reviews = FXCollections.observableArrayList();
    private final ObservableList<AdminLog> adminLogs = FXCollections.observableArrayList();

    private DemoDataStore() {
        if (!loadFromDatabase()) {
            seed();
        }
    }

    public static DemoDataStore getInstance() {
        return INSTANCE;
    }

    private boolean loadFromDatabase() {
        if (!DatabaseSettings.isEnabled()) {
            return false;
        }

        try {
            DatabaseStore db = DatabaseStore.getInstance();
            users.setAll(db.users().findAll());
            categories.setAll(db.categories().findAll());
            products.setAll(db.products().findAll());
            auctions.setAll(db.auctions().findAll());
            bids.setAll(db.bids().findAll());
            wallets.setAll(db.wallets().findAll());
            walletTransactions.setAll(db.walletTransactions().findAll());
            orders.setAll(db.orders().findAll());
            notifications.setAll(db.notifications().findAll());
            adminLogs.setAll(db.adminLogs().findAll());
            System.out.println("[DB] Da nap du lieu tu MySQL.");
            return true;
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong nap duoc MySQL, tam dung demo data: " + e.getMessage());
            return false;
        }
    }

    private void seed() {
        LocalDateTime now = LocalDateTime.now();

        users.addAll(
                new User("u-admin", "admin", "admin@auctionpro.vn", "123", "0900000001", "Ha Noi",
                        DomainEnums.Role.ADMIN, DomainEnums.UserStatus.ACTIVE, now.minusDays(120)),
                new User("u-seller", "seller", "seller@auctionpro.vn", "123", "0912000000", "12 Nguyen Hue, HCM",
                        DomainEnums.Role.SELLER, DomainEnums.UserStatus.ACTIVE, now.minusDays(90)),
                new User("u-bidder", "bidder", "bidder@auctionpro.vn", "123", "0988000000", "34 Le Loi, HCM",
                        DomainEnums.Role.BIDDER, DomainEnums.UserStatus.ACTIVE, now.minusDays(75))
        );

        categories.addAll(
                new Category("c-tech", "Công nghệ", "Laptop, camera, thiết bị số", now.minusDays(100)),
                new Category("c-art", "Nghệ thuật", "Tranh, tượng, đồ trang trí", now.minusDays(100)),
                new Category("c-fashion", "Thời trang", "Túi xách, giày, phụ kiện", now.minusDays(100))
        );

        wallets.addAll(
                new Wallet("w-admin", "u-admin", 0, 0, 0, 0, 0, now.minusDays(120)),
                new Wallet("w-seller", "u-seller", 150000000L, 0, 0, 0, 0, now.minusDays(90)),
                new Wallet("w-bidder", "u-bidder", 10000000L, 0, 10000000L, 0, 0, now.minusDays(75))
        );

        notifications.addAll(
                new Notification(nextId("nt"), "u-admin", "Hệ thống sẵn sàng",
                        "Chờ người bán đăng sản phẩm đầu tiên.", DomainEnums.NotificationType.SYSTEM, false, now.minusMinutes(1))
        );

        adminLogs.add(new AdminLog(nextId("log"), "u-admin", "SEED",
                "Khởi tạo hệ thống Auction Pro", now.minusHours(1)));
    }

    public String nextId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public ObservableList<User> users() { return users; }
    public ObservableList<Category> categories() { return categories; }
    public ObservableList<com.biddingapp.model.Product> products() { return products; }
    public ObservableList<Auction> auctions() { return auctions; }
    public ObservableList<Bid> bids() { return bids; }
    public ObservableList<Wallet> wallets() { return wallets; }
    public ObservableList<WalletTransaction> walletTransactions() { return walletTransactions; }
    public ObservableList<Order> orders() { return orders; }
    public ObservableList<Notification> notifications() { return notifications; }
    public ObservableList<Report> reports() { return reports; }
    public ObservableList<Review> reviews() { return reviews; }
    public ObservableList<AdminLog> adminLogs() { return adminLogs; }

    public Optional<User> userById(String id) {
        return users.stream().filter(user -> user.getId().equals(id)).findFirst();
    }

    public Optional<Category> categoryById(String id) {
        return categories.stream().filter(category -> category.getId().equals(id)).findFirst();
    }

    public Optional<com.biddingapp.model.Product> productById(String id) {
        return products.stream().filter(product -> product.getId().equals(id)).findFirst();
    }

    public Optional<Auction> auctionById(String id) {
        return auctions.stream().filter(auction -> auction.getId().equals(id)).findFirst();
    }

    public Optional<Auction> auctionByProductId(String productId) {
        return auctions.stream().filter(auction -> auction.getProductId().equals(productId)).findFirst();
    }

    public Optional<Wallet> walletByUserId(String userId) {
        return wallets.stream().filter(wallet -> wallet.getUserId().equals(userId)).findFirst();
    }

    public Optional<Bid> highestBid(String auctionId) {
        return bids.stream()
                .filter(bid -> bid.getAuctionId().equals(auctionId))
                .max(Comparator.comparingLong(Bid::getAmount));
    }

    public Optional<Order> orderByAuctionId(String auctionId) {
        return orders.stream().filter(order -> order.getAuctionId().equals(auctionId)).findFirst();
    }

    public long bidCount(String auctionId) {
        return bids.stream().filter(bid -> bid.getAuctionId().equals(auctionId)).count();
    }

    public synchronized Auction upsertSocketAuction(String name, long price, int remainingSeconds, String image,
                                                    boolean approved, long minStep, String sellerName, String statusText,
                                                    long buyNowPrice) {
        String cleanName = name == null ? "San pham" : name.trim();
        User seller = findOrCreateUserByName(sellerName, DomainEnums.Role.SELLER);
        Optional<com.biddingapp.model.Product> existingProduct = products.stream()
                .filter(product -> product.getName().trim().equalsIgnoreCase(cleanName))
                .findFirst();
        LocalDateTime now = LocalDateTime.now();
        DomainEnums.AuctionStatus auctionStatus = socketAuctionStatus(approved, remainingSeconds, statusText);
        DomainEnums.ProductStatus productStatus = socketProductStatus(auctionStatus);

        com.biddingapp.model.Product product;
        if (existingProduct.isPresent()) {
            product = existingProduct.get();
            product.setName(cleanName);
            product.setImage(image);
            product.setBuyNowPrice(buyNowPrice > 0 ? buyNowPrice : null);
            product.setStatus(productStatus);
        } else {
            product = new com.biddingapp.model.Product(nextId("p"), seller.getId(), defaultCategoryId(), cleanName,
                    "Sản phẩm được đồng bộ từ máy chủ, đang chờ bổ sung mô tả chi tiết.",
                    image, "Chưa cập nhật", productStatus, null,
                    "Chưa cập nhật", "Chưa cập nhật", now);
            products.add(0, product);
        }
        product.setBuyNowPrice(buyNowPrice > 0 ? buyNowPrice : null);

        Auction auction = auctionByProductId(product.getId()).orElse(null);
        LocalDateTime endTime = remainingSeconds > 0 ? now.plusSeconds(remainingSeconds) : now;
        if (auction == null) {
            auction = new Auction(nextId("a"), product.getId(), price, price, Math.max(minStep, 1),
                    now, endTime, auctionStatus, null, null, now);
            auctions.add(0, auction);
        } else {
            long durationSeconds = Math.max(Duration.between(auction.getStartTime(), auction.getEndTime()).getSeconds(), 60);
            auction.setCurrentPrice(price);
            auction.setMinStep(Math.max(minStep, 1));
            if (auctionStatus == DomainEnums.AuctionStatus.ACTIVE) {
                auction.setStartTime(now);
                auction.setEndTime(endTime);
            } else if (auction.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL) {
                auction.setEndTime(auction.getStartTime().plusSeconds(durationSeconds));
            } else {
                auction.setEndTime(endTime);
            }
            auction.setStatus(auctionStatus);
        }
        persistUser(seller);
        persistProduct(product);
        persistAuction(auction);
        return auction;
    }

    public synchronized void updateRemainingSecondsByProductName(String name, int remainingSeconds) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(name))
                .findFirst()
                .flatMap(product -> auctionByProductId(product.getId()))
                .ifPresent(auction -> {
                    auction.setEndTime(LocalDateTime.now().plusSeconds(Math.max(remainingSeconds, 0)));
                    if (remainingSeconds > 0) {
                        auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
                        productById(auction.getProductId()).ifPresent(product -> product.setStatus(DomainEnums.ProductStatus.ACTIVE));
                        persistAuction(auction);
                        productById(auction.getProductId()).ifPresent(this::persistProduct);
                    }
                });
    }

    public synchronized void approveByProductName(String name) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(name))
                .findFirst()
                .ifPresent(product -> {
                    product.setStatus(DomainEnums.ProductStatus.ACTIVE);
                    auctionByProductId(product.getId()).ifPresent(auction -> {
                        long durationSeconds = Math.max(Duration.between(auction.getStartTime(), auction.getEndTime()).getSeconds(), 60);
                        LocalDateTime now = LocalDateTime.now();
                        auction.setStartTime(now);
                        auction.setEndTime(now.plusSeconds(durationSeconds));
                        auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
                        persistAuction(auction);
                    });
                    persistProduct(product);
                });
    }

    public synchronized void removeByProductName(String name) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(name))
                .findFirst()
                .ifPresent(product -> {
                    List<String> auctionIds = auctions.stream()
                            .filter(auction -> auction.getProductId().equals(product.getId()))
                            .map(Auction::getId)
                            .toList();
                    bids.removeIf(bid -> auctionIds.contains(bid.getAuctionId()));
                    orders.removeIf(order -> auctionIds.contains(order.getAuctionId()));
                    auctions.removeIf(auction -> auction.getProductId().equals(product.getId()));
                    products.remove(product);
                    deleteProduct(product.getId());
                });
    }

    public synchronized Optional<Order> recordAuctionFinished(String productName, String winnerName, long amount) {
        return recordAuctionFinished(productName, winnerName, null, null, amount);
    }

    public synchronized void recordAuctionNoSale(String productName) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(productName))
                .findFirst()
                .flatMap(product -> auctionByProductId(product.getId()))
                .ifPresent(auction -> {
                    com.biddingapp.model.Product product = productById(auction.getProductId()).orElseThrow();
                    auction.setWinnerId(null);
                    auction.setLeadingBidderId(null);
                    auction.setStatus(DomainEnums.AuctionStatus.ENDED);
                    product.setStatus(DomainEnums.ProductStatus.UNSOLD);
                    persistProduct(product);
                    persistAuction(auction);
                });
    }

    public synchronized Optional<Order> recordAuctionFinished(String productName, String winnerName,
                                                              String winnerPhone, String winnerAddress, long amount) {
        if (winnerName == null || winnerName.isBlank() || winnerName.equalsIgnoreCase("Không có ai")) {
            return Optional.empty();
        }
        Optional<com.biddingapp.model.Product> productOpt = products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(productName))
                .findFirst();
        if (productOpt.isEmpty()) {
            return Optional.empty();
        }
        com.biddingapp.model.Product product = productOpt.get();
        Optional<Auction> auctionOpt = auctionByProductId(product.getId());
        if (auctionOpt.isEmpty()) {
            return Optional.empty();
        }
        Auction auction = auctionOpt.get();
        User winner = findOrCreateUserByName(winnerName, DomainEnums.Role.BIDDER);
        if (winnerPhone != null && !winnerPhone.isBlank() && !winnerPhone.equals("--")) {
            winner.setPhone(winnerPhone);
        }
        if (winnerAddress != null && !winnerAddress.isBlank() && !winnerAddress.equals("--")) {
            winner.setAddress(winnerAddress);
        }
        if (amount > 0) {
            auction.setCurrentPrice(amount);
        }
        auction.setWinnerId(winner.getId());
        auction.setLeadingBidderId(winner.getId());
        auction.setStatus(DomainEnums.AuctionStatus.AWAITING_PAYMENT);
        product.setStatus(DomainEnums.ProductStatus.ENDED);

        Order order = orderByAuctionId(auction.getId()).orElse(null);
        if (order == null) {
            order = new Order(nextId("o"), auction.getId(), product.getSellerId(), winner.getId(),
                    auction.getCurrentPrice(), DomainEnums.PaymentStatus.HELD, DomainEnums.ShippingStatus.WAITING,
                    DomainEnums.OrderStatus.AWAITING_PAYMENT, LocalDateTime.now());
            orders.add(order);
        } else {
            order.setSellerId(product.getSellerId());
            order.setBuyerId(winner.getId());
            order.setFinalPrice(auction.getCurrentPrice());
        }
        persistUser(winner);
        walletByUserId(winner.getId()).ifPresent(this::persistWallet);
        persistProduct(product);
        persistAuction(auction);
        persistOrder(order);
        return Optional.of(order);
    }

    public synchronized void updateOrderStatusByProductName(String productName,
                                                            DomainEnums.PaymentStatus paymentStatus,
                                                            DomainEnums.ShippingStatus shippingStatus,
                                                            DomainEnums.OrderStatus orderStatus) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(productName))
                .findFirst()
                .flatMap(product -> auctionByProductId(product.getId()))
                .ifPresent(auction -> orderByAuctionId(auction.getId()).ifPresent(order -> {
                    order.setPaymentStatus(paymentStatus);
                    order.setShippingStatus(shippingStatus);
                    order.setOrderStatus(orderStatus);

                    productById(auction.getProductId()).ifPresent(product -> {
                        if (orderStatus == DomainEnums.OrderStatus.COMPLETED) {
                            auction.setStatus(DomainEnums.AuctionStatus.COMPLETED);
                            product.setStatus(DomainEnums.ProductStatus.SOLD);
                        } else if (orderStatus == DomainEnums.OrderStatus.CANCELLED) {
                            auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
                            product.setStatus(DomainEnums.ProductStatus.CANCELLED);
                        } else if (orderStatus == DomainEnums.OrderStatus.DISPUTED) {
                            auction.setStatus(DomainEnums.AuctionStatus.DISPUTED);
                            product.setStatus(DomainEnums.ProductStatus.DISPUTED);
                        } else if (paymentStatus == DomainEnums.PaymentStatus.PAID) {
                            auction.setStatus(DomainEnums.AuctionStatus.AWAITING_PAYMENT);
                            product.setStatus(DomainEnums.ProductStatus.ENDED);
                        }
                        persistProduct(product);
                    });

                    persistAuction(auction);
                    persistOrder(order);
                }));
    }

    public synchronized Optional<Bid> recordSocketBid(String productName, long amount, String bidderName, String bidderIdOverride) {
        Optional<com.biddingapp.model.Product> productOpt = products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(productName))
                .findFirst();
        if (productOpt.isEmpty()) {
            return Optional.empty();
        }

        Optional<Auction> auctionOpt = auctionByProductId(productOpt.get().getId());
        if (auctionOpt.isEmpty()) {
            return Optional.empty();
        }

        Auction auction = auctionOpt.get();
        User bidder = bidderBySocketName(bidderName, bidderIdOverride);
        auction.setCurrentPrice(amount);
        auction.setLeadingBidderId(bidder.getId());

        Optional<Bid> existing = bids.stream()
                .filter(bid -> bid.getAuctionId().equals(auction.getId()))
                .filter(bid -> bid.getBidderId().equals(bidder.getId()))
                .filter(bid -> bid.getAmount() == amount)
                .findFirst();
        if (existing.isPresent()) {
            persistAuction(auction);
            return existing;
        }

        Bid bid = new Bid(nextId("b"), auction.getId(), bidder.getId(), amount, LocalDateTime.now());
        bids.add(0, bid);
        persistUser(bidder);
        persistAuction(auction);
        persistBid(bid);
        return Optional.of(bid);
    }

    private User findOrCreateUserByName(String name, DomainEnums.Role role) {
        String safeName = (name == null || name.isBlank()) ? role.name().toLowerCase() : name.trim();
        return users.stream()
                .filter(user -> user.getFullName().equalsIgnoreCase(safeName)
                        || user.getUsername().equalsIgnoreCase(safeName))
                .findFirst()
                .orElseGet(() -> {
                    User user = new User(nextId("u"), safeName, safeName.toLowerCase().replaceAll("\\s+", "") + "@auctionpro.vn",
                            "123", "--", "--", role, DomainEnums.UserStatus.ACTIVE, LocalDateTime.now());
                    users.add(user);
                    Wallet wallet = new Wallet(nextId("w"), user.getId(), role == DomainEnums.Role.BIDDER ? 10000000L : 0,
                            0, 0, 0, 0, LocalDateTime.now());
                    wallets.add(wallet);
                    persistUser(user);
                    persistWallet(wallet);
                    return user;
                });
    }

    private User bidderBySocketName(String bidderName, String bidderIdOverride) {
        if (bidderIdOverride != null && !bidderIdOverride.isBlank()) {
            Optional<User> override = userById(bidderIdOverride);
            if (override.isPresent()) {
                User user = override.get();
                if (bidderName != null && !bidderName.isBlank()) {
                    user.setUsername(bidderName.trim());
                    user.setFullName(bidderName.trim());
                    persistUser(user);
                }
                return user;
            }
        }
        return findOrCreateUserByName(bidderName, DomainEnums.Role.BIDDER);
    }

    private void persistUser(User user) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().users().save(user);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc user " + user.getId() + ": " + e.getMessage());
        }
    }

    private void persistProduct(com.biddingapp.model.Product product) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().products().save(product);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc product " + product.getId() + ": " + e.getMessage());
        }
    }

    private void persistAuction(Auction auction) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().auctions().save(auction);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc auction " + auction.getId() + ": " + e.getMessage());
        }
    }

    private void persistWallet(Wallet wallet) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().wallets().save(wallet);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc wallet " + wallet.getId() + ": " + e.getMessage());
        }
    }

    private void persistOrder(Order order) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().orders().save(order);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc order " + order.getId() + ": " + e.getMessage());
        }
    }

    private void persistBid(Bid bid) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().bids().insert(bid);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc bid " + bid.getId() + ": " + e.getMessage());
        }
    }

    private void deleteProduct(String productId) {
        if (!DatabaseSettings.isEnabled()) return;
        try {
            DatabaseStore.getInstance().products().deleteById(productId);
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong xoa duoc product " + productId + ": " + e.getMessage());
        }
    }

    private String defaultCategoryId() {
        return categories.isEmpty() ? "c-default" : categories.get(0).getId();
    }

    private DomainEnums.AuctionStatus socketAuctionStatus(boolean approved, int remainingSeconds, String statusText) {
        String status = statusText == null ? "" : statusText.toUpperCase();
        if (status.contains("HUY") || status.contains("CANCEL")) return DomainEnums.AuctionStatus.CANCELLED;
        if (status.contains("KET") || status.contains("END") || remainingSeconds <= 0 && approved) return DomainEnums.AuctionStatus.ENDED;
        if (approved) return DomainEnums.AuctionStatus.ACTIVE;
        return DomainEnums.AuctionStatus.PENDING_APPROVAL;
    }

    private DomainEnums.ProductStatus socketProductStatus(DomainEnums.AuctionStatus status) {
        return switch (status) {
            case ACTIVE -> DomainEnums.ProductStatus.ACTIVE;
            case ENDED, AWAITING_PAYMENT -> DomainEnums.ProductStatus.ENDED;
            case CANCELLED -> DomainEnums.ProductStatus.CANCELLED;
            case REJECTED -> DomainEnums.ProductStatus.REJECTED;
            default -> DomainEnums.ProductStatus.PENDING_APPROVAL;
        };
    }
}
