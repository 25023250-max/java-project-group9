package com.biddingapp.service;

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
        seed();
    }

    public static DemoDataStore getInstance() {
        return INSTANCE;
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
                new Category("c-watch", "Đồng hồ", "Đồng hồ cổ, đồng hồ sưu tầm", now.minusDays(100)),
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
                                                    boolean approved, long minStep, String sellerName, String statusText) {
        User seller = findOrCreateUserByName(sellerName, DomainEnums.Role.SELLER);
        Optional<com.biddingapp.model.Product> existingProduct = products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(name))
                .findFirst();
        LocalDateTime now = LocalDateTime.now();
        DomainEnums.AuctionStatus auctionStatus = socketAuctionStatus(approved, remainingSeconds, statusText);
        DomainEnums.ProductStatus productStatus = socketProductStatus(auctionStatus);

        com.biddingapp.model.Product product;
        if (existingProduct.isPresent()) {
            product = existingProduct.get();
            product.setImage(image);
            product.setStatus(productStatus);
        } else {
            product = new com.biddingapp.model.Product(nextId("p"), seller.getId(), defaultCategoryId(), name,
                    "Sản phẩm được đồng bộ từ máy chủ, đang chờ bổ sung mô tả chi tiết.",
                    image, "Chưa cập nhật", productStatus, null,
                    "Chưa cập nhật", "Chưa cập nhật", now);
            products.add(0, product);
        }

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
                    });
                });
    }

    public synchronized void removeByProductName(String name) {
        products.stream()
                .filter(product -> product.getName().equalsIgnoreCase(name))
                .findFirst()
                .ifPresent(product -> {
                    auctions.removeIf(auction -> auction.getProductId().equals(product.getId()));
                    products.remove(product);
                });
    }

    public synchronized Optional<Order> recordAuctionFinished(String productName, String winnerName, long amount) {
        return recordAuctionFinished(productName, winnerName, null, null, amount);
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
                .flatMap(auction -> orderByAuctionId(auction.getId()))
                .ifPresent(order -> {
                    order.setPaymentStatus(paymentStatus);
                    order.setShippingStatus(shippingStatus);
                    order.setOrderStatus(orderStatus);
                });
    }

    private User findOrCreateUserByName(String name, DomainEnums.Role role) {
        String safeName = (name == null || name.isBlank()) ? role.name().toLowerCase() : name.trim();
        return users.stream()
                .filter(user -> user.getFullName().equalsIgnoreCase(safeName))
                .findFirst()
                .orElseGet(() -> {
                    User user = new User(nextId("u"), safeName, safeName.toLowerCase().replaceAll("\\s+", "") + "@auctionpro.vn",
                            "123", "--", "--", role, DomainEnums.UserStatus.ACTIVE, LocalDateTime.now());
                    users.add(user);
                    wallets.add(new Wallet(nextId("w"), user.getId(), role == DomainEnums.Role.BIDDER ? 10000000L : 0,
                            0, 0, 0, 0, LocalDateTime.now()));
                    return user;
                });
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
