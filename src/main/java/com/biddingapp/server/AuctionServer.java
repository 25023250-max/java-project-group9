package com.biddingapp.server;

import com.biddingapp.database.DatabaseStore;
import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.common.NetworkConfig;
import com.biddingapp.common.security.AccountValidation;
import com.biddingapp.common.security.PasswordHasher;
import com.biddingapp.common.network.SocketMessage;
import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Order;
import com.biddingapp.model.Product;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;
import com.biddingapp.server.service.AuctionRecovery;
import com.biddingapp.server.service.ProxyBidCalculator;
import com.biddingapp.server.persistence.AuctionSessionRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AuctionServer {
    private static final int PORT = NetworkConfig.serverPort();
    private static final int ANTI_SNIPING_THRESHOLD_SECONDS = 10;
    private static final int ANTI_SNIPING_EXTENSION_SECONDS = 60;
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());
    private static final List<ServerProduct> inventory = Collections.synchronizedList(new ArrayList<>());
    private static final List<ServerBid> bidHistory = Collections.synchronizedList(new ArrayList<>());
    private static final Map<String, String> lastBidders = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Long> userBalances = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Integer> bidCounts = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Map<String, Long>> autoBidLimits = Collections.synchronizedMap(new HashMap<>());
    private static final AuctionSessionRepository auctionSessions = new AuctionSessionRepository();

    public static void main(String[] args) {
        if (!isDatabaseReady()) {
            return;
        }
        ImageHttpServer.start();
        loadAuctionStateFromDatabase();
        System.out.println("=== AUCTION SERVER RUNNING ON PORT " + PORT + " ===");
        startAuctionClock();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[SERVER] Waiting for clients...");
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("[SERVER] New client: " + socket.getInetAddress());
                new ClientHandler(socket).start();
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Error: " + e.getMessage());
        }
    }

    private static boolean isDatabaseReady() {
        try {
            DatabaseStore.getInstance().users().findAll();
            System.out.println("[DB] MySQL da san sang: " + DatabaseConnection.targetDescription());
            return true;
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong the khoi dong server: " + rootCauseMessage(e));
            System.err.println("[DB] Kiem tra MySQL, chay database/schema.sql va cau hinh "
                    + "-Dbiddingapp.db.password=MAT_KHAU_MYSQL neu root co mat khau.");
            return false;
        }
    }

    private static String rootCauseMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private static void loadAuctionStateFromDatabase() {
        DatabaseStore db = DatabaseStore.getInstance();
        Map<String, User> usersById = new HashMap<>();
        for (User user : db.users().findAll()) {
            usersById.put(user.getId(), user);
        }

        Map<String, Product> productsById = new HashMap<>();
        for (Product product : db.products().findAll()) {
            productsById.put(product.getId(), product);
        }

        Map<String, ServerProduct> productsByAuctionId = new HashMap<>();
        synchronized (inventory) {
            inventory.clear();
            for (Auction auction : db.auctions().findAll()) {
                Product product = productsById.get(auction.getProductId());
                if (product == null || auction.getStatus() == DomainEnums.AuctionStatus.REJECTED
                        || auction.getStatus() == DomainEnums.AuctionStatus.CANCELLED) {
                    continue;
                }
                User seller = usersById.get(product.getSellerId());
                ServerProduct serverProduct = toServerProduct(product, auction,
                        seller == null ? "Nguoi ban" : seller.getUsername());
                inventory.add(serverProduct);
                productsByAuctionId.put(auction.getId(), serverProduct);

                User leader = usersById.get(auction.getLeadingBidderId());
                if (leader != null) {
                    lastBidders.put(serverProduct.auctionId, leader.getUsername());
                }
            }
        }

        synchronized (bidHistory) {
            bidHistory.clear();
            bidCounts.clear();
            for (Bid bid : db.bids().findAll()) {
                ServerProduct product = productsByAuctionId.get(bid.getAuctionId());
                User bidder = usersById.get(bid.getBidderId());
                if (product == null || bidder == null) {
                    continue;
                }
                bidHistory.add(new ServerBid(product.auctionId, product.name, bid.getAmount(), bidder.getUsername(),
                        bid.getCreatedAt().format(CLOCK_FORMAT)));
                bidCounts.merge(product.auctionId, 1, Integer::sum);
            }
        }

        userBalances.clear();
        for (Wallet wallet : db.wallets().findAll()) {
            User user = usersById.get(wallet.getUserId());
            if (user != null) {
                userBalances.put(user.getUsername(), wallet.getBalance());
            }
        }

        synchronized (inventory) {
            for (ServerProduct product : inventory) {
                if ("ACTIVE".equals(product.status) && product.remainingSeconds <= 0) {
                    handleEndAuction(product);
                }
            }
        }
        System.out.println("[DB] Da nap " + inventory.size() + " phien dau gia tu MySQL.");
    }

    private static void startAuctionClock() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(() -> {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.isApproved && "ACTIVE".equals(product.status) && product.remainingSeconds > 0) {
                        product.remainingSeconds--;
                        broadcast(SocketMessage.of("TIME", "auctionId", product.auctionId,
                                "productName", product.name, "remainingSeconds", product.remainingSeconds));
                        if (product.remainingSeconds == 0) {
                            product.status = "ENDED";
                            handleEndAuction(product);
                        }
                    }
                }
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    private static void handleEndAuction(ServerProduct product) {
        String winner = lastBidders.getOrDefault(product.auctionId, "Khong co ai");
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        WinnerDetails winnerDetails = persistAuctionFinished(product, winner);

        broadcast("HIS;WIN;Chuc mung " + winner + " thang '" + product.name + "';" + time);
        broadcast(SocketMessage.of("VICTORY", "auctionId", product.auctionId, "productName", product.name,
                "price", product.price, "imageUrl", product.imagePath, "winner", winner));
        broadcast(SocketMessage.of("AUCTION_FINISH", "auctionId", product.auctionId, "productName", product.name,
                "winner", winner, "phone", winnerDetails.phone, "address", winnerDetails.address,
                "price", product.price, "imageUrl", product.imagePath, "orderId", winnerDetails.orderId));
    }

    private static void broadcast(String message) {
        broadcast(socketMessage(message));
    }

    private static void broadcast(SocketMessage message) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) {
                writer.println(message.toJson());
            }
        }
    }

    private static void send(PrintWriter writer, String message) {
        writer.println(socketMessage(message).toJson());
    }

    private static void send(PrintWriter writer, SocketMessage message) {
        writer.println(message.toJson());
    }

    private static SocketMessage socketMessage(String message) {
        String[] parts = message == null ? new String[0] : message.split(";", -1);
        String type = parts.length == 0 ? "ERROR" : parts[0];
        ServerProduct product = parts.length > 1 ? findProductByName(parts[1]) : null;
        return switch (type) {
            case "ADD" -> SocketMessage.of("ADD",
                    "productId", product == null ? "" : product.productId,
                    "auctionId", product == null ? "" : product.auctionId,
                    "productName", value(parts, 1, "San pham"),
                    "price", value(parts, 2, "0"),
                    "remainingSeconds", value(parts, 3, "0"),
                    "imageUrl", value(parts, 4, ""),
                    "approved", value(parts, 5, "FALSE"),
                    "startTime", value(parts, 6, "--:--"),
                    "endTime", value(parts, 7, "--:--"),
                    "bidStep", value(parts, 8, "1"),
                    "seller", value(parts, 9, "--"),
                    "status", value(parts, 10, "PENDING_APPROVAL"),
                    "buyNowPrice", value(parts, 11, "0"));
            case "TIME" -> SocketMessage.of("TIME", "auctionId", product == null ? "" : product.auctionId,
                    "productName", value(parts, 1, ""), "remainingSeconds", value(parts, 2, "0"));
            case "PRICE_UPDATE" -> SocketMessage.of("PRICE_UPDATE", "auctionId", product == null ? "" : product.auctionId,
                    "productName", value(parts, 1, ""), "amount", value(parts, 2, "0"),
                    "bidder", value(parts, 3, "--"), "count", value(parts, 4, "0"));
            case "BID_SYNC" -> SocketMessage.of("BID_SYNC", "auctionId", product == null ? "" : product.auctionId,
                    "productName", value(parts, 1, ""), "amount", value(parts, 2, "0"),
                    "bidder", value(parts, 3, "--"), "time", value(parts, 4, "--"));
            case "APPROVED", "REJECT" -> SocketMessage.of(type,
                    "auctionId", product == null ? "" : product.auctionId,
                    "productId", product == null ? "" : product.productId,
                    "productName", value(parts, 1, ""));
            case "AUCTION_FINISH" -> SocketMessage.of("AUCTION_FINISH",
                    "auctionId", product == null ? "" : product.auctionId, "productName", value(parts, 1, ""),
                    "winner", value(parts, 2, "--"), "phone", value(parts, 3, "--"),
                    "address", value(parts, 4, "--"), "price", value(parts, 5, "0"), "imageUrl", value(parts, 6, ""),
                    "orderId", value(parts, 7, ""));
            case "VICTORY" -> SocketMessage.of("VICTORY", "productName", value(parts, 1, ""),
                    "price", value(parts, 2, "0"), "imageUrl", value(parts, 3, ""), "winner", value(parts, 4, "--"));
            case "BALANCE_UPDATE" -> SocketMessage.of("BALANCE_UPDATE", "username", value(parts, 1, ""),
                    "balance", value(parts, 2, value(parts, 1, "0")));
            case "SYNC_STATS" -> SocketMessage.of("SYNC_STATS", "revenue", value(parts, 1, "0"), "users", value(parts, 2, "0"));
            case "ORDER_UPDATE" -> SocketMessage.of("ORDER_UPDATE", "productName", value(parts, 1, ""),
                    "paymentStatus", value(parts, 2, "HELD"), "shippingStatus", value(parts, 3, "WAITING"),
                    "orderStatus", value(parts, 4, "AWAITING_PAYMENT"));
            case "LOGIN_SUCCESS" -> SocketMessage.of("LOGIN_SUCCESS", "userId", value(parts, 1, ""),
                    "username", value(parts, 2, ""), "role", value(parts, 3, ""));
            case "REGISTER_SUCCESS" -> SocketMessage.of("REGISTER_SUCCESS", "username", value(parts, 1, ""),
                    "role", value(parts, 2, ""));
            case "POST_PRODUCT_OK" -> SocketMessage.of("POST_PRODUCT_OK", "productName", value(parts, 1, ""));
            case "AUTO_BID_OK" -> SocketMessage.of("AUTO_BID_OK", "productName", value(parts, 1, ""),
                    "maxAmount", value(parts, 2, "0"));
            case "HIS" -> SocketMessage.of("HIS", "historyType", value(parts, 1, ""),
                    "content", value(parts, 2, ""), "time", value(parts, 3, ""));
            case "ERROR" -> SocketMessage.of("ERROR", "message", value(parts, 1, "Co loi tu may chu."));
            default -> SocketMessage.of(type);
        };
    }

    private static ServerProduct findProductByName(String productName) {
        synchronized (inventory) {
            return inventory.stream()
                    .filter(product -> product.name.equalsIgnoreCase(productName))
                    .findFirst()
                    .orElse(null);
        }
    }

    private static ServerProduct findProductByAuctionId(String auctionId) {
        synchronized (inventory) {
            return inventory.stream()
                    .filter(product -> product.auctionId.equals(auctionId))
                    .findFirst()
                    .orElse(null);
        }
    }

    private static String productNameByOrderId(String orderId) {
        DatabaseStore db = DatabaseStore.getInstance();
        return db.orders().findById(orderId)
                .flatMap(order -> db.auctions().findById(order.getAuctionId()))
                .flatMap(auction -> db.products().findById(auction.getProductId()))
                .map(Product::getName)
                .orElse("");
    }

    private static SocketMessage orderMessage(String type, Order order) {
        DatabaseStore db = DatabaseStore.getInstance();
        Auction auction = db.auctions().findById(order.getAuctionId()).orElseThrow();
        Product product = db.products().findById(auction.getProductId()).orElseThrow();
        User seller = db.users().findById(order.getSellerId()).orElseThrow();
        User buyer = db.users().findById(order.getBuyerId()).orElseThrow();
        return SocketMessage.of(type, "orderId", order.getId(), "auctionId", auction.getId(),
                "productName", product.getName(), "sellerId", seller.getId(), "seller", seller.getUsername(),
                "buyerId", buyer.getId(), "buyer", buyer.getUsername(), "finalPrice", order.getFinalPrice(),
                "paymentStatus", order.getPaymentStatus().name(), "shippingStatus", order.getShippingStatus().name(),
                "orderStatus", order.getOrderStatus().name());
    }

    private static String value(String[] values, int index, String fallback) {
        return index >= 0 && index < values.length && values[index] != null && !values[index].isBlank()
                ? values[index]
                : fallback;
    }

    private static class ServerProduct {
        String productId;
        String auctionId;
        String sellerId;
        String name;
        String price;
        String imagePath;
        String seller;
        int remainingSeconds;
        long bidStep;
        long buyNowPrice;
        String categoryId;
        String categoryName;
        String description;
        String condition;
        String shippingInfo;
        String buyerNote;
        boolean isApproved;
        String status = "PENDING";
        String startTime = "--:--";
        String endTime = "--:--";
        LocalDateTime endDateTime;

        ServerProduct(String name, String price, int time, String imagePath, String seller, long bidStep, long buyNowPrice) {
            this.name = name;
            this.price = price;
            this.remainingSeconds = time;
            this.imagePath = imagePath;
            this.seller = seller;
            this.bidStep = bidStep;
            this.buyNowPrice = buyNowPrice;
        }

        SocketMessage toAddMsg() {
            return SocketMessage.of("ADD", "productId", productId, "auctionId", auctionId,
                    "productName", name, "price", price, "remainingSeconds", remainingSeconds,
                    "imageUrl", imagePath, "approved", isApproved, "startTime", startTime, "endTime", endTime,
                    "bidStep", bidStep, "seller", seller, "status", status, "buyNowPrice", buyNowPrice,
                    "categoryId", categoryId, "categoryName", categoryName, "description", description, "condition", condition,
                    "shippingInfo", shippingInfo, "buyerNote", buyerNote);
        }
    }

    private static class WinnerDetails {
        String phone = "--";
        String address = "--";
        String orderId = "";
    }

    private static ServerProduct toServerProduct(Product product, Auction auction, String sellerName) {
        int remainingSeconds;
        if (auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE) {
            remainingSeconds = AuctionRecovery.remainingSeconds(auction, LocalDateTime.now());
        } else if (auction.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL
                || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED) {
            remainingSeconds = durationSeconds(auction.getStartTime(), auction.getEndTime());
        } else {
            remainingSeconds = 0;
        }

        ServerProduct serverProduct = new ServerProduct(product.getName(), String.valueOf(auction.getCurrentPrice()),
                remainingSeconds, product.getImage(), sellerName, auction.getMinStep(),
                product.getBuyNowPrice() == null ? 0L : product.getBuyNowPrice());
        serverProduct.productId = product.getId();
        serverProduct.auctionId = auction.getId();
        serverProduct.sellerId = product.getSellerId();
        serverProduct.categoryId = product.getCategoryId();
        serverProduct.categoryName = DatabaseStore.getInstance().categories().findById(product.getCategoryId())
                .map(Category::getName)
                .orElse("");
        serverProduct.description = product.getDescription();
        serverProduct.condition = product.getCondition();
        serverProduct.shippingInfo = product.getShippingInfo();
        serverProduct.buyerNote = product.getBuyerNote();
        serverProduct.isApproved = auction.getStatus() != DomainEnums.AuctionStatus.PENDING_APPROVAL
                && auction.getStatus() != DomainEnums.AuctionStatus.DRAFT;
        serverProduct.status = auction.getStatus().name();
        serverProduct.startTime = formatTime(auction.getStartTime());
        serverProduct.endTime = formatTime(auction.getEndTime());
        serverProduct.endDateTime = auction.getEndTime();
        return serverProduct;
    }

    private static int durationSeconds(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            return 60;
        }
        return (int) Math.max(Duration.between(startTime, endTime).getSeconds(), 60);
    }

    private static String formatTime(LocalDateTime time) {
        return time == null ? "--:--" : time.format(CLOCK_FORMAT);
    }

    private static WinnerDetails persistAuctionFinished(ServerProduct serverProduct, String winnerName) {
        WinnerDetails details = new WinnerDetails();
        try {
            DatabaseStore db = DatabaseStore.getInstance();
            Product product = db.products().findById(serverProduct.productId).orElseThrow();
            Auction auction = db.auctions().findById(serverProduct.auctionId).orElseThrow();
            User winner = isNoWinner(winnerName) ? null : db.users().findByUsername(winnerName).orElse(null);

            auction.setCurrentPrice(parseLong(serverProduct.price, auction.getCurrentPrice()));
            auction.setEndTime(LocalDateTime.now());
            if (winner == null) {
                auction.setWinnerId(null);
                auction.setLeadingBidderId(null);
                auction.setStatus(DomainEnums.AuctionStatus.ENDED);
                product.setStatus(DomainEnums.ProductStatus.UNSOLD);
            } else {
                auction.setWinnerId(winner.getId());
                auction.setLeadingBidderId(winner.getId());
                auction.setStatus(DomainEnums.AuctionStatus.AWAITING_PAYMENT);
                product.setStatus(DomainEnums.ProductStatus.ENDED);
                details.phone = blankFallback(winner.getPhone(), "--");
                details.address = blankFallback(winner.getAddress(), "--");

                Order order = db.orders().findByAuctionId(auction.getId()).orElse(null);
                if (order == null) {
                    order = new Order(nextId("o"), auction.getId(), product.getSellerId(), winner.getId(),
                            auction.getCurrentPrice(), DomainEnums.PaymentStatus.HELD,
                            DomainEnums.ShippingStatus.WAITING, DomainEnums.OrderStatus.AWAITING_PAYMENT,
                            LocalDateTime.now());
                } else {
                    order.setSellerId(product.getSellerId());
                    order.setBuyerId(winner.getId());
                    order.setFinalPrice(auction.getCurrentPrice());
                }
                db.orders().save(order);
                details.orderId = order.getId();
            }
            db.products().save(product);
            db.auctions().save(auction);
            serverProduct.status = auction.getStatus().name();
            serverProduct.remainingSeconds = 0;
            serverProduct.endDateTime = auction.getEndTime();
            serverProduct.endTime = formatTime(auction.getEndTime());
        } catch (RuntimeException e) {
            System.err.println("[DB] Khong luu duoc ket qua phien " + serverProduct.name + ": "
                    + rootCauseMessage(e));
        }
        return details;
    }

    private static boolean isNoWinner(String winnerName) {
        return winnerName == null || winnerName.isBlank() || "Khong co ai".equalsIgnoreCase(winnerName);
    }

    private static String blankFallback(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String nextId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static ServerProduct persistPostedProduct(String sellerName, String name, long price, long bidStep,
                                                      int durationSeconds, String image, long buyNowPrice,
                                                      String categoryId, String categoryName, String description, String condition,
                                                      String shippingInfo, String buyerNote) {
        DatabaseStore db = DatabaseStore.getInstance();
        User seller = db.users().findByUsername(sellerName)
                .orElseThrow(() -> new IllegalStateException("Khong tim thay tai khoan seller " + sellerName));
        Category category = db.categories().findById(categoryId)
                .or(() -> db.categories().findAll().stream()
                        .filter(item -> item.getName().equalsIgnoreCase(categoryName))
                        .findFirst())
                .orElseGet(() -> {
                    Category created = new Category(categoryId == null || categoryId.isBlank() ? nextId("c") : categoryId,
                            blankFallback(categoryName, "Danh muc khac"), "Danh muc do seller tao", LocalDateTime.now());
                    db.categories().save(created);
                    return created;
                });
        String resolvedCategoryId = category.getId();

        Product product = db.products().findAll().stream()
                .filter(item -> item.getSellerId().equals(seller.getId()))
                .filter(item -> item.getName().trim().equalsIgnoreCase(name.trim()))
                .filter(item -> item.getStatus() == DomainEnums.ProductStatus.PENDING_APPROVAL
                        || item.getStatus() == DomainEnums.ProductStatus.REJECTED
                        || item.getStatus() == DomainEnums.ProductStatus.CANCELLED)
                .findFirst()
                .orElse(null);
        if (product == null) {
            product = new Product(nextId("p"), seller.getId(), resolvedCategoryId, name.trim(),
                    description, image, condition,
                    DomainEnums.ProductStatus.PENDING_APPROVAL, buyNowPrice > 0 ? buyNowPrice : null,
                    shippingInfo, buyerNote, LocalDateTime.now());
        } else {
            product.setName(name.trim());
            product.setCategoryId(resolvedCategoryId);
            product.setDescription(description);
            product.setImage(image);
            product.setCondition(condition);
            product.setStatus(DomainEnums.ProductStatus.PENDING_APPROVAL);
            product.setBuyNowPrice(buyNowPrice > 0 ? buyNowPrice : null);
            product.setShippingInfo(shippingInfo);
            product.setBuyerNote(buyerNote);
        }

        LocalDateTime now = LocalDateTime.now();
        Auction auction = db.auctions().findByProductId(product.getId()).orElse(null);
        if (auction == null) {
            auction = new Auction(nextId("a"), product.getId(), price, price, Math.max(bidStep, 1),
                    now, now.plusSeconds(durationSeconds), DomainEnums.AuctionStatus.PENDING_APPROVAL,
                    null, null, now);
        } else {
            auction.setStartPrice(price);
            auction.setCurrentPrice(price);
            auction.setMinStep(Math.max(bidStep, 1));
            auction.setStartTime(now);
            auction.setEndTime(now.plusSeconds(durationSeconds));
            auction.setWinnerId(null);
            auction.setLeadingBidderId(null);
            auction.setStatus(DomainEnums.AuctionStatus.PENDING_APPROVAL);
        }

        db.products().save(product);
        db.auctions().save(auction);
        return toServerProduct(product, auction, seller.getUsername());
    }

    private static void persistApproval(ServerProduct serverProduct) {
        DatabaseStore db = DatabaseStore.getInstance();
        Product product = db.products().findById(serverProduct.productId).orElseThrow();
        Auction auction = db.auctions().findById(serverProduct.auctionId).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        auction.setStartTime(now);
        auction.setEndTime(now.plusSeconds(Math.max(serverProduct.remainingSeconds, 60)));
        auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
        product.setStatus(DomainEnums.ProductStatus.ACTIVE);
        db.products().save(product);
        db.auctions().save(auction);

        serverProduct.isApproved = true;
        serverProduct.status = DomainEnums.AuctionStatus.ACTIVE.name();
        serverProduct.startTime = formatTime(auction.getStartTime());
        serverProduct.endTime = formatTime(auction.getEndTime());
        serverProduct.endDateTime = auction.getEndTime();
    }

    private static void persistBid(ServerProduct serverProduct, String bidderName, long amount) {
        DatabaseStore db = DatabaseStore.getInstance();
        User bidder = db.users().findByUsername(bidderName)
                .orElseThrow(() -> new IllegalStateException("Khong tim thay bidder " + bidderName));
        auctionSessions.placeBid(serverProduct.auctionId, bidder.getId(), amount, serverProduct.endDateTime);
    }

    private static void persistRejected(ServerProduct serverProduct) {
        DatabaseStore db = DatabaseStore.getInstance();
        Product product = db.products().findById(serverProduct.productId).orElseThrow();
        Auction auction = db.auctions().findById(serverProduct.auctionId).orElseThrow();
        product.setStatus(DomainEnums.ProductStatus.REJECTED);
        auction.setStatus(DomainEnums.AuctionStatus.REJECTED);
        db.products().save(product);
        db.auctions().save(auction);
    }

    private static long persistDeposit(String username, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("So tien nap phai lon hon 0");
        }
        DatabaseStore db = DatabaseStore.getInstance();
        User user = db.users().findByUsername(username).orElseThrow();
        Wallet wallet = db.wallets().findByUserId(user.getId()).orElseThrow();
        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setTotalDeposit(wallet.getTotalDeposit() + amount);
        db.wallets().save(wallet);
        db.walletTransactions().insert(new WalletTransaction(nextId("wt"), user.getId(),
                DomainEnums.WalletTransactionType.DEPOSIT, amount, "Nap tien qua socket server",
                LocalDateTime.now()));
        return wallet.getBalance();
    }

    private static long persistWithdrawal(String username, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("So tien rut phai lon hon 0");
        }
        DatabaseStore db = DatabaseStore.getInstance();
        User user = db.users().findByUsername(username).orElseThrow();
        Wallet wallet = db.wallets().findByUserId(user.getId()).orElseThrow();
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("So du kha dung khong du");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setTotalWithdraw(wallet.getTotalWithdraw() + amount);
        db.wallets().save(wallet);
        db.walletTransactions().insert(new WalletTransaction(nextId("wt"), user.getId(),
                DomainEnums.WalletTransactionType.WITHDRAW, amount, "Rut tien qua socket server",
                LocalDateTime.now()));
        return wallet.getBalance();
    }

    private static void persistOrderUpdate(String actorName, String productName, String paymentText,
                                           String shippingText, String orderText) {
        DatabaseStore db = DatabaseStore.getInstance();
        User actor = db.users().findByUsername(actorName).orElseThrow();
        Product product = db.products().findAll().stream()
                .filter(item -> item.getName().equalsIgnoreCase(productName))
                .findFirst()
                .orElseThrow();
        Auction auction = db.auctions().findByProductId(product.getId()).orElseThrow();
        Order order = db.orders().findByAuctionId(auction.getId()).orElseThrow();
        DomainEnums.PaymentStatus paymentStatus = DomainEnums.PaymentStatus.valueOf(paymentText);
        DomainEnums.ShippingStatus shippingStatus = DomainEnums.ShippingStatus.valueOf(shippingText);
        DomainEnums.OrderStatus orderStatus = DomainEnums.OrderStatus.valueOf(orderText);
        boolean buyerAction = actor.getId().equals(order.getBuyerId());
        boolean sellerAction = actor.getId().equals(order.getSellerId());
        if (!buyerAction && !sellerAction) {
            throw new IllegalArgumentException("Tai khoan khong thuoc don hang nay");
        }
        if (buyerAction && orderStatus != DomainEnums.OrderStatus.PAID
                && orderStatus != DomainEnums.OrderStatus.COMPLETED
                && orderStatus != DomainEnums.OrderStatus.CANCELLED
                && orderStatus != DomainEnums.OrderStatus.DISPUTED) {
            throw new IllegalArgumentException("Buyer khong duoc cap nhat trang thai nay");
        }
        if (sellerAction && orderStatus != DomainEnums.OrderStatus.SHIPPING
                && orderStatus != DomainEnums.OrderStatus.DISPUTED) {
            throw new IllegalArgumentException("Seller khong duoc cap nhat trang thai nay");
        }
        DomainEnums.PaymentStatus previousPaymentStatus = order.getPaymentStatus();
        order.setPaymentStatus(paymentStatus);
        order.setShippingStatus(shippingStatus);
        order.setOrderStatus(orderStatus);
        if (paymentStatus == DomainEnums.PaymentStatus.PAID && previousPaymentStatus != DomainEnums.PaymentStatus.PAID) {
            updateWalletForOrder(db, order.getBuyerId(), -order.getFinalPrice(),
                    DomainEnums.WalletTransactionType.WIN_PAYMENT, "Thanh toan don " + order.getId());
            updateWalletForOrder(db, order.getSellerId(), order.getFinalPrice(),
                    DomainEnums.WalletTransactionType.DEPOSIT, "Nhan thanh toan don " + order.getId());
        }
        if (paymentStatus == DomainEnums.PaymentStatus.REFUNDED
                && previousPaymentStatus != DomainEnums.PaymentStatus.REFUNDED) {
            updateWalletForOrder(db, order.getBuyerId(), order.getFinalPrice(),
                    DomainEnums.WalletTransactionType.ORDER_REFUND, "Hoan tien don " + order.getId());
            updateWalletForOrder(db, order.getSellerId(), -order.getFinalPrice(),
                    DomainEnums.WalletTransactionType.ORDER_REFUND, "Hoan tien cho buyer don " + order.getId());
        }
        if (orderStatus == DomainEnums.OrderStatus.COMPLETED) {
            auction.setStatus(DomainEnums.AuctionStatus.COMPLETED);
            product.setStatus(DomainEnums.ProductStatus.SOLD);
        } else if (orderStatus == DomainEnums.OrderStatus.CANCELLED) {
            auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
            product.setStatus(DomainEnums.ProductStatus.CANCELLED);
        } else if (orderStatus == DomainEnums.OrderStatus.DISPUTED) {
            auction.setStatus(DomainEnums.AuctionStatus.DISPUTED);
            product.setStatus(DomainEnums.ProductStatus.DISPUTED);
        }
        db.orders().save(order);
        db.auctions().save(auction);
        db.products().save(product);
    }

    private static Order persistOrderAction(String actorName, String orderId, String actionText) {
        DatabaseStore db = DatabaseStore.getInstance();
        User actor = db.users().findByUsername(actorName).orElseThrow();
        Order order = db.orders().findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay don hang " + orderId));
        Auction auction = db.auctions().findById(order.getAuctionId()).orElseThrow();
        Product product = db.products().findById(auction.getProductId()).orElseThrow();
        boolean buyerAction = actor.getId().equals(order.getBuyerId());
        boolean sellerAction = actor.getId().equals(order.getSellerId());
        if (!buyerAction && !sellerAction) {
            throw new IllegalArgumentException("Tai khoan khong thuoc don hang nay");
        }

        switch (actionText.toUpperCase(Locale.ROOT)) {
            case "PAY" -> {
                if (!buyerAction || order.getOrderStatus() != DomainEnums.OrderStatus.AWAITING_PAYMENT) {
                    throw new IllegalArgumentException("Don hang khong o trang thai cho thanh toan");
                }
                updateWalletForOrder(db, order.getBuyerId(), -order.getFinalPrice(),
                        DomainEnums.WalletTransactionType.WIN_PAYMENT, "Thanh toan don " + order.getId());
                updateWalletForOrder(db, order.getSellerId(), order.getFinalPrice(),
                        DomainEnums.WalletTransactionType.DEPOSIT, "Nhan thanh toan don " + order.getId());
                order.setPaymentStatus(DomainEnums.PaymentStatus.PAID);
                order.setOrderStatus(DomainEnums.OrderStatus.PAID);
            }
            case "SHIP" -> {
                if (!sellerAction || order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID) {
                    throw new IllegalArgumentException("Can thanh toan truoc khi giao hang");
                }
                order.setShippingStatus(DomainEnums.ShippingStatus.SHIPPING);
                order.setOrderStatus(DomainEnums.OrderStatus.SHIPPING);
            }
            case "RECEIVED" -> {
                if (!buyerAction || order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID) {
                    throw new IllegalArgumentException("Don hang chua duoc thanh toan");
                }
                order.setShippingStatus(DomainEnums.ShippingStatus.RECEIVED);
                order.setOrderStatus(DomainEnums.OrderStatus.COMPLETED);
                auction.setStatus(DomainEnums.AuctionStatus.COMPLETED);
                product.setStatus(DomainEnums.ProductStatus.SOLD);
            }
            case "CANCEL" -> {
                if (!buyerAction || order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED
                        || order.getOrderStatus() == DomainEnums.OrderStatus.CANCELLED) {
                    throw new IllegalArgumentException("Khong the huy don hang nay");
                }
                if (order.getPaymentStatus() == DomainEnums.PaymentStatus.PAID) {
                    updateWalletForOrder(db, order.getBuyerId(), order.getFinalPrice(),
                            DomainEnums.WalletTransactionType.ORDER_REFUND, "Hoan tien don " + order.getId());
                    updateWalletForOrder(db, order.getSellerId(), -order.getFinalPrice(),
                            DomainEnums.WalletTransactionType.ORDER_REFUND, "Hoan tien cho buyer don " + order.getId());
                    order.setPaymentStatus(DomainEnums.PaymentStatus.REFUNDED);
                }
                order.setShippingStatus(DomainEnums.ShippingStatus.WAITING);
                order.setOrderStatus(DomainEnums.OrderStatus.CANCELLED);
                auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
                product.setStatus(DomainEnums.ProductStatus.CANCELLED);
            }
            case "DISPUTE" -> {
                order.setOrderStatus(DomainEnums.OrderStatus.DISPUTED);
                auction.setStatus(DomainEnums.AuctionStatus.DISPUTED);
                product.setStatus(DomainEnums.ProductStatus.DISPUTED);
            }
            default -> throw new IllegalArgumentException("Hanh dong don hang khong hop le");
        }
        db.orders().save(order);
        db.auctions().save(auction);
        db.products().save(product);
        return order;
    }

    private static long balanceForUsername(String username) {
        DatabaseStore db = DatabaseStore.getInstance();
        User user = db.users().findByUsername(username).orElseThrow();
        return db.wallets().findByUserId(user.getId()).map(Wallet::getBalance).orElse(0L);
    }

    private static void broadcastBalanceForUserId(String userId) {
        broadcastBalanceForUserId(userId, null, 0, "");
    }

    private static void broadcastBalanceForUserId(String userId, DomainEnums.WalletTransactionType transactionType,
                                                 long amount, String description) {
        DatabaseStore db = DatabaseStore.getInstance();
        db.users().findById(userId).ifPresent(user -> db.wallets().findByUserId(userId).ifPresent(wallet -> {
            userBalances.put(user.getUsername(), wallet.getBalance());
            SocketMessage message = transactionType == null
                    ? SocketMessage.of("BALANCE_UPDATE", "username", user.getUsername(), "balance", wallet.getBalance())
                    : SocketMessage.of("BALANCE_UPDATE", "username", user.getUsername(), "balance", wallet.getBalance(),
                    "transactionType", transactionType.name(), "amount", amount, "description", description);
            broadcast(message);
        }));
    }

    private static void updateWalletForOrder(DatabaseStore db, String userId, long delta,
                                             DomainEnums.WalletTransactionType type, String description) {
        Wallet wallet = db.wallets().findByUserId(userId).orElseThrow();
        if (delta < 0 && wallet.getBalance() < -delta) {
            throw new IllegalArgumentException("So du vi khong du de thanh toan");
        }
        wallet.setBalance(wallet.getBalance() + delta);
        if (type == DomainEnums.WalletTransactionType.WIN_PAYMENT) {
            wallet.setTotalSpent(wallet.getTotalSpent() - delta);
        } else if (type == DomainEnums.WalletTransactionType.ORDER_REFUND && delta > 0) {
            wallet.setTotalSpent(Math.max(0, wallet.getTotalSpent() - delta));
        } else if (type == DomainEnums.WalletTransactionType.DEPOSIT && delta > 0) {
            wallet.setTotalDeposit(wallet.getTotalDeposit() + delta);
        }
        db.wallets().save(wallet);
        db.walletTransactions().insert(new WalletTransaction(nextId("wt"), userId, type, Math.abs(delta),
                description, LocalDateTime.now()));
    }

    private static class ServerBid {
        String auctionId;
        String productName;
        long amount;
        String bidder;
        String time;

        ServerBid(String auctionId, String productName, long amount, String bidder, String time) {
            this.auctionId = auctionId;
            this.productName = productName;
            this.amount = amount;
            this.bidder = bidder;
            this.time = time;
        }

        SocketMessage toSyncMsg() {
            return SocketMessage.of("BID_SYNC", "auctionId", auctionId, "productName", productName,
                    "amount", amount, "bidder", bidder, "time", time);
        }
    }

    private static class BidResult {
        boolean success;
        boolean ended;
        String error;
    }

    private static class ClientHandler extends Thread {
        private final Socket socket;
        private PrintWriter out;
        private String clientName = "anonymous";
        private boolean authenticated;
        private DomainEnums.Role authenticatedRole;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

                String firstLine = in.readLine();
                if (firstLine != null) {
                    handleFirstLine(firstLine);
                }

                clientWriters.add(out);
                broadcastStats();
                if (authenticated) {
                    send(out, "BALANCE_UPDATE;" + clientName + ";" + userBalances.getOrDefault(clientName, 0L));
                    sendAllProductsToThisClient();
                }

                String message;
                while ((message = in.readLine()) != null) {
                    handleCommand(message);
                }
            } catch (Exception e) {
                System.out.println("[DISCONNECT] " + clientName + " - " + e.getMessage());
            } finally {
                clientWriters.remove(out);
                broadcastStats();
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }

        private void handleFirstLine(String line) {
            String[] parts = commandParts(SocketMessage.fromJson(line));
            if ("LOGIN".equals(parts[0])) {
                handleLogin(parts);
            } else if ("REGISTER".equals(parts[0])) {
                handleRegister(parts);
            } else {
                send(out, "ERROR;Vui long dang nhap truoc khi su dung he thong");
            }
        }

        private void handleCommand(String message) {
            String time = new SimpleDateFormat("HH:mm").format(new Date());
            String[] parts = commandParts(SocketMessage.fromJson(message));
            String command = parts[0];

            System.out.println("[CMD] " + clientName + ": " + message);

            if ("LOGIN".equals(command)) {
                handleLogin(parts);
                return;
            }
            if ("REGISTER".equals(command)) {
                handleRegister(parts);
                return;
            }
            if (!authenticated) {
                send(out, "ERROR;Vui long dang nhap truoc khi su dung he thong");
                return;
            }

            switch (command) {
                case "USER" -> send(out, "ERROR;Khong the thay doi tai khoan sau khi dang nhap");
                case "POST_PRODUCT" -> {
                    if (requireRole(DomainEnums.Role.SELLER)) handlePostProduct(parts, time);
                }
                case "BID_REQUEST" -> {
                    if (requireRole(DomainEnums.Role.BIDDER)) handleBidRequest(parts, time);
                }
                case "AUTO_BID" -> {
                    if (requireRole(DomainEnums.Role.BIDDER)) handleAutoBid(parts);
                }
                case "APPROVE" -> {
                    if (requireRole(DomainEnums.Role.ADMIN)) handleApprove(parts);
                }
                case "RELOAD" -> {
                    send(out, "BALANCE_UPDATE;" + clientName + ";" + userBalances.getOrDefault(clientName, 0L));
                    sendAllProductsToThisClient();
                }
                case "REJECT" -> {
                    if (requireRole(DomainEnums.Role.ADMIN)) handleReject(parts);
                }
                case "DELETE_PRODUCT" -> {
                    if (requireRole(DomainEnums.Role.SELLER)) handleSellerDelete(parts);
                }
                case "DEPOSIT_REQUEST" -> {
                    if (requireRole(DomainEnums.Role.BIDDER)) handleDeposit(parts);
                }
                case "WITHDRAW_REQUEST" -> {
                    if (requireRole(DomainEnums.Role.BIDDER)) handleWithdraw(parts);
                }
                case "ORDER_UPDATE" -> {
                    if (requireRole(DomainEnums.Role.SELLER, DomainEnums.Role.BIDDER) && parts.length >= 5) {
                        try {
                            persistOrderUpdate(clientName, parts[1], parts[2], parts[3], parts[4]);
                            broadcast(String.join(";", parts));
                        } catch (RuntimeException e) {
                            send(out, "ERROR;Khong luu duoc trang thai don hang: " + rootCauseMessage(e));
                        }
                    }
                }
                case "ORDER_ACTION" -> {
                    if (requireRole(DomainEnums.Role.SELLER, DomainEnums.Role.BIDDER) && parts.length >= 3) {
                        try {
                            Order order = persistOrderAction(clientName, parts[1], parts[2]);
                            if ("PAY".equalsIgnoreCase(parts[2])) {
                                broadcastBalanceForUserId(order.getBuyerId(), DomainEnums.WalletTransactionType.WIN_PAYMENT,
                                        order.getFinalPrice(), "Thanh toan don " + order.getId());
                                broadcastBalanceForUserId(order.getSellerId(), DomainEnums.WalletTransactionType.DEPOSIT,
                                        order.getFinalPrice(), "Nhan thanh toan don " + order.getId());
                            } else if ("CANCEL".equalsIgnoreCase(parts[2])
                                    && order.getPaymentStatus() == DomainEnums.PaymentStatus.REFUNDED) {
                                broadcastBalanceForUserId(order.getBuyerId(), DomainEnums.WalletTransactionType.ORDER_REFUND,
                                        order.getFinalPrice(), "Hoan tien don " + order.getId());
                                broadcastBalanceForUserId(order.getSellerId(), DomainEnums.WalletTransactionType.ORDER_REFUND,
                                        order.getFinalPrice(), "Hoan tien cho buyer don " + order.getId());
                            } else {
                                broadcastBalanceForUserId(order.getBuyerId());
                                broadcastBalanceForUserId(order.getSellerId());
                            }
                            broadcast(orderMessage("ORDER_UPDATE", order));
                        } catch (RuntimeException e) {
                            send(out, "ERROR;Khong cap nhat duoc don hang: " + rootCauseMessage(e));
                        }
                    }
                }
                default -> send(out, "ERROR;Lenh khong hop le: " + command);
            }
        }

        private void handleLogin(String[] parts) {
            String username = value(parts, 1, "").trim();
            String password = value(parts, 2, "");
            String validationError = AccountValidation.validateLogin(username, password);
            if (validationError != null) {
                send(out, "ERROR;" + validationError);
                return;
            }

            try {
                DatabaseStore db = DatabaseStore.getInstance();
                User user = db.users().findByUsername(username).orElse(null);
                if (user == null || !PasswordHasher.verify(password, user.getPassword())) {
                    send(out, "ERROR;Tai khoan hoac mat khau khong dung");
                    return;
                }
                if (user.getStatus() == DomainEnums.UserStatus.LOCKED) {
                    send(out, "ERROR;Tai khoan da bi khoa");
                    return;
                }
                if (!PasswordHasher.isHashed(user.getPassword())) {
                    user.setPassword(PasswordHasher.hash(password));
                    db.users().update(user);
                }

                clientName = user.getUsername();
                authenticated = true;
                authenticatedRole = user.getRole();
                long balance = db.wallets().findByUserId(user.getId())
                        .map(Wallet::getBalance)
                        .orElse(0L);
                userBalances.put(clientName, balance);
                send(out, "LOGIN_SUCCESS;" + user.getId() + ";" + clientName + ";" + user.getRole().name());
                send(out, "BALANCE_UPDATE;" + clientName + ";" + balance);
                sendAllProductsToThisClient();
                System.out.println("[LOGIN] " + clientName + " - " + user.getRole());
            } catch (Exception e) {
                String error = rootCauseMessage(e);
                send(out, "ERROR;Khong the dang nhap vao MySQL: " + error);
                System.err.println("[LOGIN ERROR] " + error);
            }
        }

        private boolean requireRole(DomainEnums.Role... roles) {
            for (DomainEnums.Role role : roles) {
                if (authenticatedRole == role) {
                    return true;
                }
            }
            send(out, "ERROR;Tai khoan khong co quyen thuc hien thao tac nay");
            return false;
        }

        private void handleRegister(String[] parts) {
            String username = value(parts, 1, "").trim();
            String password = value(parts, 2, "");
            String fullName = value(parts, 3, username).trim();
            String email = value(parts, 4, username + "@auctionpro.vn").trim();
            String roleText = value(parts, 5, "BIDDER").trim();

            String validationError = AccountValidation.validateRegistration(fullName, email, username, password, roleText);
            if (validationError != null) {
                send(out, "ERROR;" + validationError);
                return;
            }
            DomainEnums.Role role = parseRole(roleText);

            try {
                DatabaseStore db = DatabaseStore.getInstance();
                if (db.users().findByUsername(username).isPresent()) {
                    send(out, "ERROR;Ten dang nhap da ton tai");
                    return;
                }
                if (!email.isBlank() && db.users().findByEmail(email).isPresent()) {
                    send(out, "ERROR;Email da ton tai");
                    return;
                }

                String userId = "u-" + UUID.randomUUID().toString().substring(0, 8);
                long initialBalance = role == DomainEnums.Role.BIDDER ? 10000000L : 0L;
                User user = new User(userId, username, fullName, email, PasswordHasher.hash(password), "--", "--",
                        role, DomainEnums.UserStatus.ACTIVE, LocalDateTime.now());
                Wallet wallet = new Wallet("w-" + UUID.randomUUID().toString().substring(0, 8), userId,
                        initialBalance, 0, initialBalance, 0, 0, LocalDateTime.now());

                db.users().insert(user);
                db.wallets().insert(wallet);
                userBalances.put(username, initialBalance);
                send(out, "REGISTER_SUCCESS;" + username + ";" + role.name());
                System.out.println("[REGISTER] Saved to MySQL: " + username);
            } catch (Exception e) {
                String error = rootCauseMessage(e);
                send(out, "ERROR;Khong luu duoc tai khoan vao MySQL: " + error);
                System.err.println("[REGISTER ERROR] " + error);
            }
        }

        private void handlePostProduct(String[] parts, String time) {
            String name = value(parts, 1, "San pham");
            long price = parseLong(value(parts, 2, "0"), 0);
            long step = parseLong(value(parts, 3, "1"), 1);
            int minutes = (int) Math.max(parseLong(value(parts, 4, "1"), 1), 1);
            String image = value(parts, 5, "");
            long buyNow = parseLong(value(parts, 6, "0"), 0);
            if (price <= 0 || step <= 0) {
                send(out, "ERROR;Gia khoi diem va buoc gia phai lon hon 0");
                return;
            }

            ServerProduct product;
            try {
                product = persistPostedProduct(clientName, name, price, step, minutes * 60, image, buyNow,
                        value(parts, 7, ""), value(parts, 8, ""), value(parts, 9, ""), value(parts, 10, ""),
                        value(parts, 11, ""), value(parts, 12, ""));
                synchronized (inventory) {
                    inventory.removeIf(item -> item.name.equalsIgnoreCase(name.trim())
                            && item.seller.equalsIgnoreCase(clientName) && !item.isApproved);
                    inventory.add(product);
                }
            } catch (RuntimeException e) {
                send(out, "ERROR;Khong luu duoc san pham vao MySQL: " + rootCauseMessage(e));
                return;
            }
            send(out, "POST_PRODUCT_OK;" + product.name);
            broadcast(product.toAddMsg());
            broadcast("HIS;NEW;" + clientName + " dang hang: " + product.name + ";" + time);
        }

        private void handleAutoBid(String[] parts) {
            String productName = value(parts, 1, "");
            long maxAmount = parseLong(value(parts, 2, "0"), 0);
            ServerProduct target = findActiveProduct(productName);
            if (target == null) {
                send(out, "ERROR;San pham khong ton tai hoac chua duoc duyet");
                return;
            }

            long currentPrice = parseLong(target.price, 0);
            long minimum = currentPrice + target.bidStep;
            if (maxAmount < minimum) {
                send(out, "ERROR;Auto-bid toi da phai >= " + minimum);
                return;
            }
            if (maxAmount > userBalances.getOrDefault(clientName, 0L)) {
                send(out, "ERROR;So du khong du cho muc auto-bid nay");
                return;
            }

            synchronized (autoBidLimits) {
                autoBidLimits.computeIfAbsent(target.auctionId, ignored -> new HashMap<>())
                        .put(clientName, maxAmount);
            }
            send(out, "AUTO_BID_OK;" + target.name + ";" + maxAmount);
            broadcast("HIS;AUTO;" + clientName + " bat auto-bid toi da " + maxAmount + " cho " + target.name
                    + ";" + new SimpleDateFormat("HH:mm").format(new Date()));
            runAutoBids(target);
        }

        private void handleBidRequest(String[] parts, String time) {
            String productName = value(parts, 1, "");
            long bidAmount = parseLong(value(parts, 2, "0"), 0);
            long userBalance = userBalances.getOrDefault(clientName, 0L);

            ServerProduct target = findActiveProduct(productName);

            if (target == null) {
                send(out, "ERROR;San pham khong ton tai hoac da ket thuc");
                return;
            }

            long currentPrice = parseLong(target.price, 0);
            if (bidAmount < currentPrice + target.bidStep) {
                send(out, "ERROR;Gia phai >= " + (currentPrice + target.bidStep));
                return;
            }
            if (bidAmount > userBalance) {
                send(out, "ERROR;So du khong du");
                return;
            }

            BidResult result = placeServerBid(target, clientName, bidAmount, time, false);
            if (!result.success) {
                send(out, "ERROR;" + result.error);
                return;
            }
            if (!result.ended) {
                runAutoBids(target);
            }
        }

        private ServerProduct findActiveProduct(String auctionId) {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if ((product.auctionId.equals(auctionId.trim()) || product.name.equalsIgnoreCase(auctionId.trim()))
                            && product.isApproved && product.remainingSeconds > 0) {
                        return product;
                    }
                }
            }
            return null;
        }

        private BidResult placeServerBid(ServerProduct target, String bidder, long bidAmount, String time, boolean automatic) {
            BidResult result = new BidResult();
            synchronized (target) {
                long currentPrice = parseLong(target.price, 0);
                if (bidAmount < currentPrice + target.bidStep) {
                    result.error = "Gia phai >= " + (currentPrice + target.bidStep);
                    return result;
                }
                if (bidAmount > userBalances.getOrDefault(bidder, 0L)) {
                    result.error = "So du khong du";
                    return result;
                }

                target.price = String.valueOf(bidAmount);
                boolean extendedByAntiSniping = maybeExtendAuction(target, bidAmount);
                try {
                    persistBid(target, bidder, bidAmount);
                } catch (RuntimeException e) {
                    target.price = String.valueOf(currentPrice);
                    result.error = "Khong luu duoc bid vao MySQL: " + rootCauseMessage(e);
                    return result;
                }
                lastBidders.put(target.auctionId, bidder);
                int count = bidCounts.getOrDefault(target.auctionId, 0) + 1;
                bidCounts.put(target.auctionId, count);
                bidHistory.add(new ServerBid(target.auctionId, target.name, bidAmount, bidder, time));

                broadcast(SocketMessage.of("PRICE_UPDATE", "auctionId", target.auctionId, "productName", target.name,
                        "amount", bidAmount, "bidder", bidder, "count", count));
                broadcast("HIS;" + (automatic ? "AUTO" : "BID") + ";" + bidder
                        + (automatic ? " auto-bid " : " tra ") + bidAmount + " cho " + target.name + ";" + time);
                if (extendedByAntiSniping) {
                    broadcast(SocketMessage.of("TIME", "auctionId", target.auctionId,
                            "productName", target.name, "remainingSeconds", target.remainingSeconds));
                }
                if (target.buyNowPrice > 0 && bidAmount >= target.buyNowPrice) {
                    target.remainingSeconds = 0;
                    target.status = "ENDED";
                    broadcast(SocketMessage.of("TIME", "auctionId", target.auctionId,
                            "productName", target.name, "remainingSeconds", 0));
                    handleEndAuction(target);
                    result.ended = true;
                }
            }

            result.success = true;
            return result;
        }

        private boolean maybeExtendAuction(ServerProduct target, long bidAmount) {
            if ((target.buyNowPrice <= 0 || bidAmount < target.buyNowPrice)
                    && target.remainingSeconds > 0
                    && target.remainingSeconds <= ANTI_SNIPING_THRESHOLD_SECONDS) {
                target.remainingSeconds += ANTI_SNIPING_EXTENSION_SECONDS;
                target.endDateTime = LocalDateTime.now().plusSeconds(target.remainingSeconds);
                target.endTime = formatTime(target.endDateTime);
                System.out.println("[ANTI-SNIPING] Extended " + target.name + " by "
                        + ANTI_SNIPING_EXTENSION_SECONDS + "s, remaining=" + target.remainingSeconds);
                return true;
            }
            return false;
        }

        private void runAutoBids(ServerProduct target) {
            String time = new SimpleDateFormat("HH:mm").format(new Date());
            Map<String, Long> limits;
            synchronized (autoBidLimits) {
                Map<String, Long> raw = autoBidLimits.get(target.auctionId);
                if (raw == null || raw.isEmpty()) return;
                limits = new HashMap<>(raw);
            }

            long currentPrice = parseLong(target.price, 0);
            String currentLeader = lastBidders.getOrDefault(target.auctionId, "");
            ProxyBidCalculator.nextBid(currentPrice, target.bidStep, currentLeader, limits, userBalances)
                    .ifPresent(decision -> placeServerBid(target, decision.bidder(), decision.amount(), time, true));
        }

        private void handleApprove(String[] parts) {
            String approveName = value(parts, 1, "");
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.auctionId.equals(approveName) || product.name.equals(approveName)) {
                        try {
                            persistApproval(product);
                        } catch (RuntimeException e) {
                            send(out, "ERROR;Khong duyet duoc san pham trong MySQL: " + rootCauseMessage(e));
                            return;
                        }
                        broadcast(SocketMessage.of("APPROVED", "auctionId", product.auctionId,
                                "productName", product.name));
                        broadcast(product.toAddMsg());
                        return;
                    }
                }
            }
        }

        private void handleReject(String[] parts) {
            String productName = value(parts, 1, "");
            String displayName = productName;
            String auctionId = productName;
            String productId = "";
            synchronized (inventory) {
                ServerProduct product = inventory.stream()
                        .filter(item -> item.auctionId.equals(productName) || item.name.equals(productName))
                        .findFirst()
                        .orElse(null);
                if (product != null) {
                    displayName = product.name;
                    auctionId = product.auctionId;
                    productId = product.productId;
                    try {
                        persistRejected(product);
                    } catch (RuntimeException e) {
                        send(out, "ERROR;Khong tu choi duoc san pham trong MySQL: " + rootCauseMessage(e));
                        return;
                    }
                    inventory.remove(product);
                }
            }
            removeServerProductState(auctionId);
            broadcast(SocketMessage.of("REJECT", "auctionId", auctionId, "productId", productId, "productName", displayName));
        }

        private void handleSellerDelete(String[] parts) {
            String productName = value(parts, 1, "");
            String displayName = productName;
            String auctionId = productName;
            String productId = "";
            synchronized (inventory) {
                ServerProduct product = inventory.stream()
                        .filter(item -> item.auctionId.equals(productName) || item.name.equals(productName))
                        .findFirst()
                        .orElse(null);
                if (product == null) {
                    send(out, "ERROR;Khong tim thay san pham de xoa");
                    return;
                }
                if (!product.seller.equalsIgnoreCase(clientName)) {
                    send(out, "ERROR;Seller chi duoc xoa san pham cua minh");
                    return;
                }
                displayName = product.name;
                auctionId = product.auctionId;
                productId = product.productId;
                try {
                    persistRejected(product);
                } catch (RuntimeException e) {
                    send(out, "ERROR;Khong xoa duoc san pham trong MySQL: " + rootCauseMessage(e));
                    return;
                }
                inventory.remove(product);
            }
            removeServerProductState(auctionId);
            broadcast(SocketMessage.of("REJECT", "auctionId", auctionId, "productId", productId, "productName", displayName));
        }

        private void removeServerProductState(String auctionId) {
            if (auctionId == null || auctionId.isBlank()) {
                return;
            }
            synchronized (bidHistory) {
                bidHistory.removeIf(bid -> auctionId.equals(bid.auctionId));
            }
            bidCounts.remove(auctionId);
            lastBidders.remove(auctionId);
            autoBidLimits.remove(auctionId);
        }

        private void handleDeposit(String[] parts) {
            long depositAmount = parseLong(value(parts, 1, "0"), 0);
            long balance;
            try {
                balance = persistDeposit(clientName, depositAmount);
            } catch (RuntimeException e) {
                send(out, "ERROR;Khong nap duoc tien vao MySQL: " + rootCauseMessage(e));
                return;
            }
            userBalances.put(clientName, balance);
            send(out, SocketMessage.of("BALANCE_UPDATE", "username", clientName, "balance", balance,
                    "transactionType", DomainEnums.WalletTransactionType.DEPOSIT.name(), "amount", depositAmount,
                    "description", "Nap tien qua socket server"));
            broadcastStats();
        }

        private void handleWithdraw(String[] parts) {
            long withdrawAmount = parseLong(value(parts, 1, "0"), 0);
            long balance;
            try {
                balance = persistWithdrawal(clientName, withdrawAmount);
            } catch (RuntimeException e) {
                send(out, "ERROR;Khong rut duoc tien tu MySQL: " + rootCauseMessage(e));
                return;
            }
            userBalances.put(clientName, balance);
            send(out, SocketMessage.of("BALANCE_UPDATE", "username", clientName, "balance", balance,
                    "transactionType", DomainEnums.WalletTransactionType.WITHDRAW.name(), "amount", withdrawAmount,
                    "description", "Rut tien qua socket server"));
        }

        private void sendAllProductsToThisClient() {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    send(out, product.toAddMsg());
                }
            }
            synchronized (bidHistory) {
                for (ServerBid bid : bidHistory) {
                    send(out, bid.toSyncMsg());
                }
            }
            sendOrdersToThisClient();
        }

        private void sendOrdersToThisClient() {
            DatabaseStore db = DatabaseStore.getInstance();
            User currentUser = db.users().findByUsername(clientName).orElse(null);
            if (currentUser == null) {
                return;
            }
            for (Order order : db.orders().findAll()) {
                Auction auction = db.auctions().findById(order.getAuctionId()).orElse(null);
                if (auction == null || auction.getStatus() == DomainEnums.AuctionStatus.REJECTED
                        || auction.getStatus() == DomainEnums.AuctionStatus.CANCELLED) {
                    continue;
                }
                Product product = db.products().findById(auction.getProductId()).orElse(null);
                if (product == null || product.getStatus() == DomainEnums.ProductStatus.REJECTED
                        || product.getStatus() == DomainEnums.ProductStatus.CANCELLED) {
                    continue;
                }
                if (authenticatedRole == DomainEnums.Role.ADMIN
                        || currentUser.getId().equals(order.getSellerId())
                        || currentUser.getId().equals(order.getBuyerId())) {
                    send(out, orderMessage("ORDER_SYNC", order));
                }
            }
        }

        private String[] commandParts(SocketMessage message) {
            return switch (message.type()) {
                case "LOGIN" -> new String[] {"LOGIN", message.value("username", ""), message.value("password", "")};
                case "REGISTER" -> new String[] {"REGISTER", message.value("username", ""), message.value("password", ""),
                        message.value("fullName", ""), message.value("email", ""), message.value("role", "BIDDER")};
                case "POST_PRODUCT" -> new String[] {"POST_PRODUCT", message.value("productName", "San pham"),
                        message.value("price", "0"), message.value("bidStep", "1"), message.value("durationMinutes", "1"),
                        message.value("imageUrl", ""), message.value("buyNowPrice", "0"),
                        message.value("categoryId", ""), message.value("categoryName", ""),
                        message.value("description", ""), message.value("condition", ""),
                        message.value("shippingInfo", ""), message.value("buyerNote", "")};
                case "BID_REQUEST" -> new String[] {"BID_REQUEST", message.value("auctionId", ""),
                        message.value("amount", "0")};
                case "AUTO_BID" -> new String[] {"AUTO_BID", message.value("auctionId", ""),
                        message.value("maxAmount", "0")};
                case "APPROVE", "REJECT", "DELETE_PRODUCT" -> new String[] {message.type(), message.value("auctionId", "")};
                case "DEPOSIT_REQUEST", "WITHDRAW_REQUEST" -> new String[] {message.type(), message.value("amount", "0")};
                case "ORDER_UPDATE" -> new String[] {"ORDER_UPDATE", productNameByOrderId(message.value("orderId", "")),
                        message.value("paymentStatus", "HELD"), message.value("shippingStatus", "WAITING"),
                        message.value("orderStatus", "AWAITING_PAYMENT")};
                case "ORDER_ACTION" -> new String[] {"ORDER_ACTION", message.value("orderId", ""),
                        message.value("action", "")};
                case "RELOAD", "USER" -> new String[] {message.type()};
                default -> new String[] {message.type()};
            };
        }

        private String value(String[] parts, int index, String fallback) {
            return index >= 0 && index < parts.length && parts[index] != null && !parts[index].isBlank()
                    ? parts[index]
                    : fallback;
        }

        private long parseLong(String value, long fallback) {
            try {
                return Long.parseLong(value.trim());
            } catch (Exception ignored) {
                return fallback;
            }
        }

        private DomainEnums.Role parseRole(String value) {
            String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
            return switch (normalized) {
                case "SELLER", "NGUOI_BAN", "NGUOI BAN" -> DomainEnums.Role.SELLER;
                case "ADMIN" -> DomainEnums.Role.ADMIN;
                default -> DomainEnums.Role.BIDDER;
            };
        }
    }

    private static void broadcastStats() {
        long revenue = 0L;
        synchronized (inventory) {
            for (ServerProduct product : inventory) {
                if (product.remainingSeconds <= 0) {
                    revenue += parseLong(product.price, 0);
                }
            }
        }
        broadcast("SYNC_STATS;" + revenue + ";" + clientWriters.size());
    }

    private static long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
