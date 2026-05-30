package com.biddingapp.sever;

import com.biddingapp.database.DatabaseStore;
import com.biddingapp.common.NetworkConfig;
import com.biddingapp.common.security.AccountValidation;
import com.biddingapp.common.security.PasswordHasher;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Calendar;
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

class AuctionServer {
    private static final int PORT = NetworkConfig.serverPort();
    private static final int ANTI_SNIPING_THRESHOLD_SECONDS = 10;
    private static final int ANTI_SNIPING_EXTENSION_SECONDS = 60;

    private static final Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());
    private static final List<ServerProduct> inventory = Collections.synchronizedList(new ArrayList<>());
    private static final List<ServerBid> bidHistory = Collections.synchronizedList(new ArrayList<>());
    private static final Map<String, String> lastBidders = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Long> userBalances = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Integer> bidCounts = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Map<String, Long>> autoBidLimits = Collections.synchronizedMap(new HashMap<>());

    public static void main(String[] args) {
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

    private static void startAuctionClock() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(() -> {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.isApproved && product.remainingSeconds > 0) {
                        product.remainingSeconds--;
                        broadcast("TIME;" + product.name + ";" + product.remainingSeconds);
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
        String winner = lastBidders.getOrDefault(product.name, "Khong co ai");
        String time = new SimpleDateFormat("HH:mm").format(new Date());

        broadcast("HIS;WIN;Chuc mung " + winner + " thang '" + product.name + "';" + time);
        broadcast("VICTORY;" + product.name + ";" + product.price + ";" + product.imagePath + ";" + winner);
        broadcast("AUCTION_FINISH;" + product.name + ";" + winner + ";0912345678;Ha Noi;" + product.price + ";" + product.imagePath);
    }

    private static void broadcast(String message) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) {
                writer.println(message);
            }
        }
    }

    private static class ServerProduct {
        String name;
        String price;
        String imagePath;
        String seller;
        int remainingSeconds;
        long bidStep;
        long buyNowPrice;
        boolean isApproved;
        String status = "PENDING";
        String startTime = "--:--";
        String endTime = "--:--";

        ServerProduct(String name, String price, int time, String imagePath, String seller, long bidStep, long buyNowPrice) {
            this.name = name;
            this.price = price;
            this.remainingSeconds = time;
            this.imagePath = imagePath;
            this.seller = seller;
            this.bidStep = bidStep;
            this.buyNowPrice = buyNowPrice;
        }

        String toAddMsg() {
            return "ADD;" + name + ";" + price + ";" + remainingSeconds + ";" + imagePath
                    + ";" + (isApproved ? "TRUE" : "FALSE")
                    + ";" + startTime + ";" + endTime
                    + ";" + bidStep + ";" + seller + ";" + status + ";" + buyNowPrice;
        }
    }

    private static class ServerBid {
        String productName;
        long amount;
        String bidder;
        String time;

        ServerBid(String productName, long amount, String bidder, String time) {
            this.productName = productName;
            this.amount = amount;
            this.bidder = bidder;
            this.time = time;
        }

        String toSyncMsg() {
            return "BID_SYNC;" + productName + ";" + amount + ";" + bidder + ";" + time;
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
                    out.println("BALANCE_UPDATE;" + clientName + ";" + userBalances.getOrDefault(clientName, 0L));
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
            String[] parts = split(line);
            if ("LOGIN".equals(parts[0])) {
                handleLogin(parts);
            } else if ("REGISTER".equals(parts[0])) {
                handleRegister(parts);
            } else {
                out.println("ERROR;Vui long dang nhap truoc khi su dung he thong");
            }
        }

        private void handleCommand(String message) {
            String time = new SimpleDateFormat("HH:mm").format(new Date());
            String[] parts = split(message);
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
                out.println("ERROR;Vui long dang nhap truoc khi su dung he thong");
                return;
            }

            switch (command) {
                case "USER" -> out.println("ERROR;Khong the thay doi tai khoan sau khi dang nhap");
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
                    out.println("BALANCE_UPDATE;" + clientName + ";" + userBalances.getOrDefault(clientName, 0L));
                    sendAllProductsToThisClient();
                }
                case "REJECT" -> {
                    if (requireRole(DomainEnums.Role.ADMIN)) handleReject(parts);
                }
                case "DEPOSIT_REQUEST" -> {
                    if (requireRole(DomainEnums.Role.BIDDER)) handleDeposit(parts);
                }
                case "ORDER_UPDATE" -> {
                    if (requireRole(DomainEnums.Role.SELLER, DomainEnums.Role.BIDDER) && parts.length >= 5) {
                        broadcast(String.join(";", parts));
                    }
                }
                default -> out.println("ERROR;Lenh khong hop le: " + command);
            }
        }

        private void handleLogin(String[] parts) {
            String username = value(parts, 1, "").trim();
            String password = value(parts, 2, "");
            String validationError = AccountValidation.validateLogin(username, password);
            if (validationError != null) {
                out.println("ERROR;" + validationError);
                return;
            }

            try {
                DatabaseStore db = DatabaseStore.getInstance();
                User user = db.users().findByUsername(username).orElse(null);
                if (user == null || !PasswordHasher.verify(password, user.getPassword())) {
                    out.println("ERROR;Tai khoan hoac mat khau khong dung");
                    return;
                }
                if (user.getStatus() == DomainEnums.UserStatus.LOCKED) {
                    out.println("ERROR;Tai khoan da bi khoa");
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
                out.println("LOGIN_SUCCESS;" + user.getId() + ";" + clientName + ";" + user.getRole().name());
                out.println("BALANCE_UPDATE;" + clientName + ";" + balance);
                sendAllProductsToThisClient();
                System.out.println("[LOGIN] " + clientName + " - " + user.getRole());
            } catch (Exception e) {
                out.println("ERROR;Khong the dang nhap vao MySQL: " + e.getMessage());
                System.err.println("[LOGIN ERROR] " + e.getMessage());
            }
        }

        private boolean requireRole(DomainEnums.Role... roles) {
            for (DomainEnums.Role role : roles) {
                if (authenticatedRole == role) {
                    return true;
                }
            }
            out.println("ERROR;Tai khoan khong co quyen thuc hien thao tac nay");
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
                out.println("ERROR;" + validationError);
                return;
            }
            DomainEnums.Role role = parseRole(roleText);

            try {
                DatabaseStore db = DatabaseStore.getInstance();
                if (db.users().findByUsername(username).isPresent()) {
                    out.println("ERROR;Ten dang nhap da ton tai");
                    return;
                }
                if (!email.isBlank() && db.users().findByEmail(email).isPresent()) {
                    out.println("ERROR;Email da ton tai");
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
                out.println("REGISTER_SUCCESS;" + username + ";" + role.name());
                System.out.println("[REGISTER] Saved to MySQL: " + username);
            } catch (Exception e) {
                out.println("ERROR;Khong luu duoc tai khoan vao MySQL: " + e.getMessage());
                System.err.println("[REGISTER ERROR] " + e.getMessage());
            }
        }

        private void handlePostProduct(String[] parts, String time) {
            String name = value(parts, 1, "San pham");
            String price = value(parts, 2, "0");
            long step = parseLong(value(parts, 3, "1"), 1);
            int minutes = (int) Math.max(parseLong(value(parts, 4, "1"), 1), 1);
            String image = value(parts, 5, "");
            long buyNow = parseLong(value(parts, 6, "0"), 0);

            ServerProduct product;
            synchronized (inventory) {
                product = inventory.stream()
                        .filter(item -> item.name.equalsIgnoreCase(name.trim()))
                        .filter(item -> item.seller.equalsIgnoreCase(clientName))
                        .filter(item -> !item.isApproved)
                        .findFirst()
                        .orElse(null);
                if (product == null) {
                    product = new ServerProduct(name.trim(), price, minutes * 60, image, clientName, step, buyNow);
                    inventory.add(product);
                } else {
                    product.price = price;
                    product.remainingSeconds = minutes * 60;
                    product.imagePath = image;
                    product.bidStep = step;
                    product.buyNowPrice = buyNow;
                    product.status = "PENDING";
                }
            }
            out.println("POST_PRODUCT_OK;" + product.name);
            broadcast(product.toAddMsg());
            broadcast("HIS;NEW;" + clientName + " dang hang: " + product.name + ";" + time);
        }

        private void handleAutoBid(String[] parts) {
            String productName = value(parts, 1, "");
            long maxAmount = parseLong(value(parts, 2, "0"), 0);
            ServerProduct target = findActiveProduct(productName);
            if (target == null) {
                out.println("ERROR;San pham khong ton tai hoac chua duoc duyet");
                return;
            }

            long currentPrice = parseLong(target.price, 0);
            long minimum = currentPrice + target.bidStep;
            if (maxAmount < minimum) {
                out.println("ERROR;Auto-bid toi da phai >= " + minimum);
                return;
            }
            if (maxAmount > userBalances.getOrDefault(clientName, 0L)) {
                out.println("ERROR;So du khong du cho muc auto-bid nay");
                return;
            }

            synchronized (autoBidLimits) {
                autoBidLimits.computeIfAbsent(target.name.toLowerCase(Locale.ROOT), ignored -> new HashMap<>())
                        .put(clientName, maxAmount);
            }
            out.println("AUTO_BID_OK;" + target.name + ";" + maxAmount);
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
                out.println("ERROR;San pham khong ton tai hoac da ket thuc");
                return;
            }

            long currentPrice = parseLong(target.price, 0);
            if (bidAmount < currentPrice + target.bidStep) {
                out.println("ERROR;Gia phai >= " + (currentPrice + target.bidStep));
                return;
            }
            if (bidAmount > userBalance) {
                out.println("ERROR;So du khong du");
                return;
            }

            BidResult result = placeServerBid(target, clientName, bidAmount, time, false);
            if (!result.success) {
                out.println("ERROR;" + result.error);
                return;
            }
            if (!result.ended) {
                runAutoBids(target);
            }
        }

        private ServerProduct findActiveProduct(String productName) {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.name.equalsIgnoreCase(productName.trim()) && product.isApproved && product.remainingSeconds > 0) {
                        return product;
                    }
                }
            }
            return null;
        }

        private BidResult placeServerBid(ServerProduct target, String bidder, long bidAmount, String time, boolean automatic) {
            BidResult result = new BidResult();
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
            lastBidders.put(target.name, bidder);
            int count = bidCounts.getOrDefault(target.name, 0) + 1;
            bidCounts.put(target.name, count);
            bidHistory.add(new ServerBid(target.name, bidAmount, bidder, time));

            boolean extendedByAntiSniping = maybeExtendAuction(target, bidAmount);
            broadcast("PRICE_UPDATE;" + target.name + ";" + bidAmount + ";" + bidder + ";" + count);
            broadcast("HIS;" + (automatic ? "AUTO" : "BID") + ";" + bidder
                    + (automatic ? " auto-bid " : " tra ") + bidAmount + " cho " + target.name + ";" + time);
            if (extendedByAntiSniping) {
                broadcast("TIME;" + target.name + ";" + target.remainingSeconds);
            }
            if (target.buyNowPrice > 0 && bidAmount >= target.buyNowPrice) {
                target.remainingSeconds = 0;
                target.status = "ENDED";
                broadcast("TIME;" + target.name + ";0");
                handleEndAuction(target);
                result.ended = true;
            }

            result.success = true;
            return result;
        }

        private boolean maybeExtendAuction(ServerProduct target, long bidAmount) {
            if ((target.buyNowPrice <= 0 || bidAmount < target.buyNowPrice)
                    && target.remainingSeconds > 0
                    && target.remainingSeconds <= ANTI_SNIPING_THRESHOLD_SECONDS) {
                target.remainingSeconds += ANTI_SNIPING_EXTENSION_SECONDS;
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.SECOND, target.remainingSeconds);
                target.endTime = new SimpleDateFormat("HH:mm").format(calendar.getTime());
                System.out.println("[ANTI-SNIPING] Extended " + target.name + " by "
                        + ANTI_SNIPING_EXTENSION_SECONDS + "s, remaining=" + target.remainingSeconds);
                return true;
            }
            return false;
        }

        private void runAutoBids(ServerProduct target) {
            String time = new SimpleDateFormat("HH:mm").format(new Date());
            String productKey = target.name.toLowerCase(Locale.ROOT);

            Map<String, Long> limits;
            synchronized (autoBidLimits) {
                Map<String, Long> raw = autoBidLimits.get(productKey);
                if (raw == null || raw.isEmpty()) return;
                limits = new HashMap<>(raw);
            }

            long currentPrice = parseLong(target.price, 0);
            long nextAmount = currentPrice + target.bidStep;
            String currentLeader = lastBidders.getOrDefault(target.name, "");

            Map<String, Long> candidates = new HashMap<>();
            for (Map.Entry<String, Long> entry : limits.entrySet()) {
                String bidder = entry.getKey();
                long effectiveLimit = Math.min(entry.getValue(), userBalances.getOrDefault(bidder, 0L));
                if (!bidder.equalsIgnoreCase(currentLeader) && effectiveLimit < nextAmount) {
                    continue;
                }
                candidates.put(bidder, effectiveLimit);
            }

            if (!currentLeader.isBlank()) {
                candidates.merge(currentLeader, currentPrice, Math::max);
            }

            String winner = null;
            long winnerLimit = -1;
            String runnerUp = null;
            long runnerUpLimit = -1;
            for (Map.Entry<String, Long> entry : candidates.entrySet()) {
                String bidder = entry.getKey();
                long limit = entry.getValue();
                if (isBetterProxyCandidate(bidder, limit, winner, winnerLimit, currentLeader)) {
                    runnerUp = winner;
                    runnerUpLimit = winnerLimit;
                    winner = bidder;
                    winnerLimit = limit;
                } else if (isBetterProxyCandidate(bidder, limit, runnerUp, runnerUpLimit, currentLeader)) {
                    runnerUp = bidder;
                    runnerUpLimit = limit;
                }
            }

            if (winner == null || !limits.containsKey(winner)) {
                return;
            }

            long winPrice = runnerUp == null
                    ? nextAmount
                    : Math.min(winnerLimit, runnerUpLimit + target.bidStep);

            if (!winner.equalsIgnoreCase(currentLeader)) {
                if (winnerLimit < nextAmount) {
                    return;
                }
                winPrice = Math.max(winPrice, nextAmount);
            }

            if (winPrice <= currentPrice || winPrice > winnerLimit) {
                return;
            }

            placeServerBid(target, winner, winPrice, time, true);
        }

        private boolean isBetterProxyCandidate(String bidder, long limit, String currentBest,
                                               long currentBestLimit, String currentLeader) {
            if (currentBest == null) {
                return true;
            }
            if (limit != currentBestLimit) {
                return limit > currentBestLimit;
            }
            boolean bidderIsLeader = bidder.equalsIgnoreCase(currentLeader);
            boolean bestIsLeader = currentBest.equalsIgnoreCase(currentLeader);
            if (bidderIsLeader != bestIsLeader) {
                return bidderIsLeader;
            }
            return bidder.compareToIgnoreCase(currentBest) < 0;
        }

        private void handleApprove(String[] parts) {
            String approveName = value(parts, 1, "");
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.name.equals(approveName)) {
                        product.isApproved = true;
                        product.status = "ACTIVE";
                        Calendar calendar = Calendar.getInstance();
                        product.startTime = new SimpleDateFormat("HH:mm").format(calendar.getTime());
                        calendar.add(Calendar.SECOND, product.remainingSeconds);
                        product.endTime = new SimpleDateFormat("HH:mm").format(calendar.getTime());
                        broadcast("APPROVED;" + approveName);
                        broadcast(product.toAddMsg());
                        return;
                    }
                }
            }
        }

        private void handleReject(String[] parts) {
            String productName = value(parts, 1, "");
            synchronized (inventory) {
                inventory.removeIf(product -> product.name.equals(productName));
            }
            broadcast("REJECT;" + productName);
        }

        private void handleDeposit(String[] parts) {
            long depositAmount = parseLong(value(parts, 1, "0"), 0);
            long current = userBalances.getOrDefault(clientName, 0L);
            userBalances.put(clientName, current + depositAmount);
            out.println("BALANCE_UPDATE;" + clientName + ";" + (current + depositAmount));
            broadcastStats();
        }

        private void sendAllProductsToThisClient() {
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    out.println(product.toAddMsg());
                }
            }
            synchronized (bidHistory) {
                for (ServerBid bid : bidHistory) {
                    out.println(bid.toSyncMsg());
                }
            }
        }

        private String[] split(String message) {
            return message == null ? new String[0] : message.split(";", -1);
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
