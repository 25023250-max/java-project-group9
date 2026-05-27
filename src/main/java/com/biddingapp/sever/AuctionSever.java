package com.biddingapp.sever;

import com.biddingapp.database.DatabaseStore;
import com.biddingapp.common.NetworkConfig;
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

    private static final Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());
    private static final List<ServerProduct> inventory = Collections.synchronizedList(new ArrayList<>());
    private static final List<ServerBid> bidHistory = Collections.synchronizedList(new ArrayList<>());
    private static final Map<String, String> lastBidders = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Long> userBalances = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Integer> bidCounts = Collections.synchronizedMap(new HashMap<>());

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

        if (!winner.equals("Khong co ai")) {
            long winPrice = Long.parseLong(product.price);
            long currentBalance = userBalances.getOrDefault(winner, 0L);
            userBalances.put(winner, currentBalance - winPrice);
            broadcast("BALANCE_UPDATE;" + winner + ";" + (currentBalance - winPrice));
        }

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
                    + ";" + bidStep + ";" + seller + ";" + status;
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

    private static class ClientHandler extends Thread {
        private final Socket socket;
        private PrintWriter out;
        private String clientName = "anonymous";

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
                out.println("BALANCE_UPDATE;" + clientName + ";" + userBalances.getOrDefault(clientName, 0L));
                sendAllProductsToThisClient();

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
            if ("REGISTER".equals(parts[0])) {
                handleRegister(parts);
                clientName = value(parts, 1, clientName);
            } else if ("USER".equals(parts[0])) {
                identify(value(parts, 1, clientName));
            } else {
                identify(line);
            }
        }

        private void handleCommand(String message) {
            String time = new SimpleDateFormat("HH:mm").format(new Date());
            String[] parts = split(message);
            String command = parts[0];

            System.out.println("[CMD] " + clientName + ": " + message);

            switch (command) {
                case "USER" -> identify(value(parts, 1, clientName));
                case "REGISTER" -> handleRegister(parts);
                case "POST_PRODUCT" -> handlePostProduct(parts, time);
                case "BID_REQUEST" -> handleBidRequest(parts, time);
                case "APPROVE" -> handleApprove(parts);
                case "RELOAD" -> sendAllProductsToThisClient();
                case "REJECT" -> handleReject(parts);
                case "DEPOSIT_REQUEST" -> handleDeposit(parts);
                case "ORDER_UPDATE" -> {
                    if (parts.length >= 5) {
                        broadcast(String.join(";", parts));
                    }
                }
                default -> out.println("ERROR;Lenh khong hop le: " + command);
            }
        }

        private void identify(String username) {
            clientName = username == null || username.isBlank() ? clientName : username.trim();
            userBalances.putIfAbsent(clientName, 10000000L);
            out.println("BALANCE_UPDATE;" + clientName + ";" + userBalances.get(clientName));
            System.out.println("[USER] " + clientName);
        }

        private void handleRegister(String[] parts) {
            String username = value(parts, 1, "").trim();
            String password = value(parts, 2, "").trim();
            String fullName = value(parts, 3, username).trim();
            String email = value(parts, 4, username + "@auctionpro.vn").trim();
            DomainEnums.Role role = parseRole(value(parts, 5, "BIDDER"));

            if (username.isBlank() || password.isBlank()) {
                out.println("ERROR;Ten dang nhap va mat khau khong duoc rong");
                return;
            }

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
                User user = new User(userId, username, fullName, email, password, "--", "--",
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
            int minutes = (int) parseLong(value(parts, 4, "1"), 1);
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

        private void handleBidRequest(String[] parts, String time) {
            String productName = value(parts, 1, "");
            long bidAmount = parseLong(value(parts, 2, "0"), 0);
            long userBalance = userBalances.getOrDefault(clientName, 0L);

            ServerProduct target = null;
            synchronized (inventory) {
                for (ServerProduct product : inventory) {
                    if (product.name.equalsIgnoreCase(productName.trim()) && product.isApproved && product.remainingSeconds > 0) {
                        target = product;
                        break;
                    }
                }
            }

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

            target.price = String.valueOf(bidAmount);
            lastBidders.put(productName, clientName);
            int count = bidCounts.getOrDefault(productName, 0) + 1;
            bidCounts.put(productName, count);
            bidHistory.add(new ServerBid(productName, bidAmount, clientName, time));

            broadcast("PRICE_UPDATE;" + productName + ";" + bidAmount + ";" + clientName + ";" + count);
            broadcast("HIS;BID;" + clientName + " tra " + bidAmount + " cho " + productName + ";" + time);
            if (target.buyNowPrice > 0 && bidAmount >= target.buyNowPrice) {
                target.remainingSeconds = 0;
                target.status = "ENDED";
                broadcast("TIME;" + target.name + ";0");
                handleEndAuction(target);
            }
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
