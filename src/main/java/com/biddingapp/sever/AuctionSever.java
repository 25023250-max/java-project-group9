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

    public static void main(String[] args) {
        System.out.println("=== HỆ THỐNG MÁY CHỦ ĐẤU GIÁ PRO 2026 (Port: 1234) ===");

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(() -> {
            synchronized (inventory) {
                Iterator<ServerProduct> it = inventory.iterator();
                while (it.hasNext()) {
                    ServerProduct p = it.next();
                    if (p.isApproved && p.remainingSeconds > 0) {
                        p.remainingSeconds--;
                        broadcast("TIME;" + p.name + ";" + p.remainingSeconds);
                        if (p.remainingSeconds == 0) handleEndAuction(p);
                    }
                }
            }
        }, 0, 1, TimeUnit.SECONDS);

        try (ServerSocket serverSocket = new ServerSocket(1234)) {
            while (true) {
                Socket socket = serverSocket.accept();
                new ClientHandler(socket).start();
            }
        } catch (IOException e) { System.err.println("Lỗi Server: " + e.getMessage()); }
    }

    private static void handleEndAuction(ServerProduct p) {
        String winner = lastBidders.getOrDefault(p.name, "Không có ai");
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        broadcast("HIS;WIN;Chúc mừng " + winner + " thắng '" + p.name + "'!;" + time);
        broadcast("VICTORY;" + p.name + ";" + p.price + ";" + p.imagePath);
        broadcast("AUCTION_FINISH;" + p.name + ";" + winner + ";0912345678;Hà Nội;" + p.price + ";" + p.imagePath);
    }

    private static void broadcast(String message) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) writer.println(message);
        }
    }

    private static class ServerProduct {
        String name, price, imagePath;
        int remainingSeconds;
        boolean isApproved = false;

        public ServerProduct(String name, String price, int time, String imagePath) {
            this.name = name; this.price = price; this.remainingSeconds = time; this.imagePath = imagePath;
        }

        public String toAddMsg() {
            return "ADD;" + name + ";" + price + ";" + remainingSeconds + ";" + imagePath + ";" + (isApproved ? "TRUE" : "FALSE");
        }
    }

    private static class ClientHandler extends Thread {
        private Socket socket;
        private PrintWriter out;
        private String clientName = "Người ẩn danh";

        public ClientHandler(Socket socket) { this.socket = socket; }

        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                String firstLine = in.readLine();
                if (firstLine != null) {
                    this.clientName = firstLine.startsWith("USER|") ? firstLine.split("\\|")[1] : firstLine;
                    userBalances.putIfAbsent(clientName, 10000000L);
                }

                clientWriters.add(out);
                out.println("BALANCE_UPDATE;" + userBalances.get(clientName));

                synchronized (inventory) { for (ServerProduct p : inventory) out.println(p.toAddMsg()); }

                String message;
                while ((message = in.readLine()) != null) {
                    String time = new SimpleDateFormat("HH:mm").format(new Date());
                    String[] parts = message.split(";");
                    String command = parts[0];

                    switch (command) {
                        case "POST_PRODUCT":
                            // Nhận từ Seller: POST_PRODUCT;Tên;Giá;Bước;ThờiGian;Ảnh
                            ServerProduct newP = new ServerProduct(parts[1], parts[2], Integer.parseInt(parts[4]) * 60, parts[5]);
                            inventory.add(newP);
                            broadcast(newP.toAddMsg());
                            broadcast("HIS;NEW;" + clientName + " đăng hàng: " + parts[1] + ";" + time);
                            break;

                        case "BID_REQUEST":
                            long bidAmount = Long.parseLong(parts[2]);
                            if (bidAmount <= userBalances.get(clientName)) {
                                updatePrice(parts[1], parts[2]);
                                lastBidders.put(parts[1], clientName);
                                broadcast("PRICE_UPDATE;" + parts[1] + ";" + bidAmount + ";" + clientName + ";1");
                            }
                            break;

                        case "APPROVE":
                            synchronized (inventory) {
                                for (ServerProduct p : inventory) if (p.name.equals(parts[1])) p.isApproved = true;
                            }
                            broadcast("APPROVED;" + parts[1]);
                            break;
                    }
                }
            } catch (Exception e) { } finally { clientWriters.remove(out); }
        }

        private void updatePrice(String name, String newPrice) {
            synchronized (inventory) {
                for (ServerProduct p : inventory) if (p.name.equals(name)) p.price = newPrice;
            }
        }
    }
}