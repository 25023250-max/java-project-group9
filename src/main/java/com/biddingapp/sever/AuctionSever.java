package com.biddingapp.sever;

import java.io.*;
import java.net.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.concurrent.*;

class AuctionServer {
    private static Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());
    private static List<ServerProduct> inventory = Collections.synchronizedList(new ArrayList<>());
    private static List<String> bidHistory = Collections.synchronizedList(new ArrayList<>());
    private static Map<String, String> lastBidders = Collections.synchronizedMap(new HashMap<>());
    private static Map<String, Long> userBalances = Collections.synchronizedMap(new HashMap<>());
    private static Map<String, Integer> bidCounts = Collections.synchronizedMap(new HashMap<>());

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║   HỆ THỐNG MÁY CHỦ ĐẤU GIÁ PRO 2026          ║");
        System.out.println("║   Port: 1234 | Status: RUNNING               ║");
        System.out.println("╚══════════════════════════════════════════════╝");

        // Bộ đếm ngược mỗi giây
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(() -> {
            synchronized (inventory) {
                for (ServerProduct p : inventory) {
                    if (p.isApproved && p.remainingSeconds > 0) {
                        p.remainingSeconds--;
                        broadcast("TIME;" + p.name + ";" + p.remainingSeconds);
                        if (p.remainingSeconds == 0) {
                            p.status = "KẾT THÚC";
                            handleEndAuction(p);
                        }
                    }
                }
            }
        }, 0, 1, TimeUnit.SECONDS);

        try (ServerSocket serverSocket = new ServerSocket(1234)) {
            System.out.println("[SERVER] Đang chờ kết nối...");
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("[SERVER] Client mới kết nối: " + socket.getInetAddress());
                new ClientHandler(socket).start();
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Lỗi: " + e.getMessage());
        }
    }

    private static void handleEndAuction(ServerProduct p) {
        String winner = lastBidders.getOrDefault(p.name, "Không có ai");
        String time = new SimpleDateFormat("HH:mm").format(new Date());

        System.out.println("[AUCTION END] " + p.name + " → Winner: " + winner + " | Price: " + p.price);

        // Trừ tiền người thắng
        if (!winner.equals("Không có ai")) {
            long winPrice = Long.parseLong(p.price);
            long currentBalance = userBalances.getOrDefault(winner, 0L);
            userBalances.put(winner, currentBalance - winPrice);

            // Gửi cập nhật số dư cho tất cả (winner sẽ nhận)
            broadcast("BALANCE_UPDATE;" + winner + ";" + (currentBalance - winPrice));
        }

        broadcast("HIS;WIN;Chúc mừng " + winner + " thắng '" + p.name + "'!;" + time);
        broadcast("VICTORY;" + p.name + ";" + p.price + ";" + p.imagePath + ";" + winner);
        broadcast("AUCTION_FINISH;" + p.name + ";" + winner + ";0912345678;Hà Nội;" + p.price + ";" + p.imagePath);
    }

    private static void broadcast(String message) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) {
                writer.println(message);
            }
        }
    }

    // ====== MODEL SẢN PHẨM TRÊN SERVER ======
    private static class ServerProduct {
        String name, price, imagePath, seller;
        int remainingSeconds;
        long bidStep;
        boolean isApproved = false;
        String status = "CHỜ DUYỆT";
        String startTime = "--:--";
        String endTime = "--:--";

        public ServerProduct(String name, String price, int time, String imagePath, String seller, long bidStep) {
            this.name = name;
            this.price = price;
            this.remainingSeconds = time;
            this.imagePath = imagePath;
            this.seller = seller;
            this.bidStep = bidStep;
        }

        // Format: ADD;name;price;remainingSeconds;image;approved;startTime;endTime;bidStep;seller;status
        public String toAddMsg() {
            return "ADD;" + name + ";" + price + ";" + remainingSeconds + ";" + imagePath
                    + ";" + (isApproved ? "TRUE" : "FALSE")
                    + ";" + startTime + ";" + endTime
                    + ";" + bidStep + ";" + seller + ";" + status;
        }
    }

    // ====== XỬ LÝ TỪNG CLIENT ======
    private static class ClientHandler extends Thread {
        private Socket socket;
        private PrintWriter out;
        private String clientName = "Ẩn danh";

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Nhận tên user
                String firstLine = in.readLine();
                if (firstLine != null) {
                    this.clientName = firstLine.startsWith("USER;") ? firstLine.split(";")[1] : firstLine;
                    userBalances.putIfAbsent(clientName, 10000000L);
                    System.out.println("[LOGIN] " + clientName + " đã đăng nhập.");
                }

                clientWriters.add(out);
                broadcastStats();

                // Gửi số dư
                out.println("BALANCE_UPDATE;" + clientName + ";" + userBalances.get(clientName));

                // Gửi tất cả sản phẩm hiện có
                synchronized (inventory) {
                    for (ServerProduct p : inventory) {
                        out.println(p.toAddMsg());
                    }
                }

                // Lắng nghe lệnh
                String message;
                while ((message = in.readLine()) != null) {
                    String time = new SimpleDateFormat("HH:mm").format(new Date());
                    String[] parts = message.split(";");
                    String command = parts[0];

                    System.out.println("[CMD] " + clientName + ": " + message);

                    switch (command) {
                        case "POST_PRODUCT": {
                            // POST_PRODUCT;Tên;Giá;Bước;ThờiGian(phút);Ảnh
                            String pName = parts[1];
                            String pPrice = parts[2];
                            long pStep = Long.parseLong(parts[3]);
                            int pTime = Integer.parseInt(parts[4]) * 60; // phút → giây
                            String pImg = parts[5];

                            ServerProduct newP = new ServerProduct(pName, pPrice, pTime, pImg, clientName, pStep);
                            inventory.add(newP);
                            broadcast(newP.toAddMsg());
                            broadcast("HIS;NEW;" + clientName + " đăng hàng: " + pName + ";" + time);
                            System.out.println("[PRODUCT] " + clientName + " đăng: " + pName);
                            break;
                        }

                        case "BID_REQUEST": {
                            // BID_REQUEST;productName;amount
                            String bidProduct = parts[1];
                            long bidAmount = Long.parseLong(parts[2]);
                            long userBalance = userBalances.getOrDefault(clientName, 0L);

                            // Tìm sản phẩm
                            ServerProduct target = null;
                            synchronized (inventory) {
                                for (ServerProduct p : inventory) {
                                    if (p.name.equals(bidProduct) && p.isApproved && p.remainingSeconds > 0) {
                                        target = p;
                                        break;
                                    }
                                }
                            }

                            if (target == null) {
                                out.println("ERROR;Sản phẩm không tồn tại hoặc đã kết thúc");
                                break;
                            }

                            long currentPrice = Long.parseLong(target.price);

                            // Kiểm tra bước giá tối thiểu
                            if (bidAmount < currentPrice + target.bidStep) {
                                out.println("ERROR;Giá phải >= " + (currentPrice + target.bidStep) + " (bước giá: " + target.bidStep + ")");
                                break;
                            }

                            // Kiểm tra số dư
                            if (bidAmount > userBalance) {
                                out.println("ERROR;Số dư không đủ");
                                break;
                            }

                            // Cập nhật giá
                            target.price = String.valueOf(bidAmount);
                            lastBidders.put(bidProduct, clientName);
                            int count = bidCounts.getOrDefault(bidProduct, 0) + 1;
                            bidCounts.put(bidProduct, count);

                            broadcast("PRICE_UPDATE;" + bidProduct + ";" + bidAmount + ";" + clientName + ";" + count);
                            broadcast("HIS;BID;" + clientName + " trả " + bidAmount + " cho " + bidProduct + ";" + time);
                            System.out.println("[BID] " + clientName + ": " + bidAmount + " → " + bidProduct);
                            break;
                        }

                        case "APPROVE": {
                            String approveName = parts[1];
                            synchronized (inventory) {
                                for (ServerProduct p : inventory) {
                                    if (p.name.equals(approveName)) {
                                        p.isApproved = true;
                                        p.status = "ĐANG ĐẤU GIÁ";

                                        // Tính thời gian bắt đầu và kết thúc
                                        Calendar cal = Calendar.getInstance();
                                        p.startTime = new SimpleDateFormat("HH:mm").format(cal.getTime());
                                        cal.add(Calendar.SECOND, p.remainingSeconds);
                                        p.endTime = new SimpleDateFormat("HH:mm").format(cal.getTime());

                                        System.out.println("[APPROVE] " + approveName + " | " + p.startTime + " → " + p.endTime);
                                        break;
                                    }
                                }
                            }
                            broadcast("APPROVED;" + approveName);
                            // Gửi lại thông tin đầy đủ sản phẩm đã duyệt
                            synchronized (inventory) {
                                for (ServerProduct p : inventory) {
                                    if (p.name.equals(approveName)) {
                                        broadcast(p.toAddMsg());
                                        break;
                                    }
                                }
                            }
                            break;
                        }

                        case "RELOAD":
                            synchronized (inventory) {
                                for (ServerProduct p : inventory) {
                                    out.println(p.toAddMsg());
                                }
                            }
                            break;

                        case "REJECT": {
                            synchronized (inventory) {
                                inventory.removeIf(p -> p.name.equals(parts[1]));
                            }
                            broadcast("REJECT;" + parts[1]);
                            break;
                        }

                        case "DEPOSIT_REQUEST": {
                            long depositAmount = Long.parseLong(parts[1]);
                            long current = userBalances.getOrDefault(clientName, 0L);
                            userBalances.put(clientName, current + depositAmount);
                            out.println("BALANCE_UPDATE;" + clientName + ";" + (current + depositAmount));
                            broadcastStats();
                            System.out.println("[DEPOSIT] " + clientName + " nạp " + depositAmount);
                            break;
                        }

                        case "ORDER_UPDATE": {
                            // ORDER_UPDATE;productName;paymentStatus;shippingStatus;orderStatus
                            if (parts.length >= 5) {
                                broadcast(message);
                                System.out.println("[ORDER] " + clientName + ": " + message);
                            }
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("[DISCONNECT] " + clientName);
            } finally {
                clientWriters.remove(out);
                broadcastStats();
            }
        }
    }

    private static void broadcastStats() {
        long revenue = 0L;
        synchronized (inventory) {
            for (ServerProduct p : inventory) {
                if (p.remainingSeconds <= 0) {
                    try {
                        revenue += Long.parseLong(p.price);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        broadcast("SYNC_STATS;" + revenue + ";" + clientWriters.size());
    }
}
