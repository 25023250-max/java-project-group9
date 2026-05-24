package com.biddingapp.client;

import com.biddingapp.client.controller.AdminController;
import com.biddingapp.client.controller.BidderController;
import com.biddingapp.client.controller.HelloController;
import com.biddingapp.client.controller.SellerController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class SocketClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Object controller;

    public SocketClient(String host, int port) {
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            new Thread(this::listenToServer).start();
            System.out.println("Kết nối Server thành công: " + host + ":" + port);
        } catch (IOException e) {
            System.err.println("Không kết nối được Server: " + e.getMessage());
        }
    }

    public void send(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    public void setController(Object controller) {
        this.controller = controller;
    }

    private void listenToServer() {
        try {
            String response;
            while ((response = in.readLine()) != null) {
                String[] parts = response.split(";");
                String type = parts[0];
                String fullResponse = response;

                if (controller instanceof AdminController ac) {
                    handleAdmin(ac, type, parts);
                } else if (controller instanceof SellerController sc) {
                    handleSeller(sc, type, parts);
                } else if (controller instanceof BidderController bc) {
                    handleBidder(bc, type, parts);
                } else if (controller instanceof HelloController hc) {
                    hc.handleServerMessage(fullResponse);
                }
            }
        } catch (IOException e) {
            System.err.println("Mất kết nối Server: " + e.getMessage());
        }
    }

    private void handleAdmin(AdminController ac, String type, String[] parts) {
        switch (type) {
            case "ADD" -> {
                String name = value(parts, 1, "Sản phẩm");
                String price = value(parts, 2, "0");
                String time = value(parts, 3, "0");
                String image = value(parts, 4, "");
                boolean approved = "TRUE".equals(value(parts, 5, "FALSE"));
                long bidStep = parseLong(value(parts, 8, "1"), 1);
                String seller = value(parts, 9, "Người bán");
                String status = value(parts, 10, "Chờ duyệt");
                ac.onNewProductAdded(name, price, time, image, approved, bidStep, seller, status);
            }
            case "PRICE_UPDATE" -> ac.onNewBidReceived(value(parts, 3, "--"),
                    parseLong(value(parts, 2, "0"), 0), value(parts, 1, "--"));
            case "SYNC_STATS" -> ac.syncStats(parseLong(value(parts, 1, "0"), 0),
                    (int) parseLong(value(parts, 2, "0"), 0));
            case "APPROVED" -> ac.onProductApproved(value(parts, 1, ""));
            case "TIME" -> ac.onTimeUpdate(value(parts, 1, ""), (int) parseLong(value(parts, 2, "0"), 0));
            case "REJECT" -> ac.onProductRemoved(value(parts, 1, ""));
            case "AUCTION_FINISH" -> ac.onAuctionFinished(value(parts, 1, "--"), value(parts, 2, "--"),
                    value(parts, 3, "--"), value(parts, 4, "--"), parseLong(value(parts, 5, "0"), 0),
                    value(parts, 6, ""));
            case "ORDER_UPDATE" -> ac.onOrderUpdated(value(parts, 1, "--"), value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"), value(parts, 4, "AWAITING_PAYMENT"));
            default -> {
            }
        }
    }

    private void handleSeller(SellerController sc, String type, String[] parts) {
        switch (type) {
            case "ADD" -> {
                String name = value(parts, 1, "Sản phẩm");
                String price = value(parts, 2, "0");
                String time = value(parts, 3, "0");
                String image = value(parts, 4, "");
                boolean approved = "TRUE".equals(value(parts, 5, "FALSE"));
                String start = value(parts, 6, "--:--");
                String end = value(parts, 7, "--:--");
                long step = parseLong(value(parts, 8, "1"), 1);
                String seller = value(parts, 9, "--");
                String status = value(parts, 10, "Chờ duyệt");
                sc.onProductAdded(name, price, time, image, approved, start, end, step, seller, status);
            }
            case "AUCTION_FINISH" -> sc.onAuctionFinished(value(parts, 1, "--"), value(parts, 2, "--"),
                    value(parts, 3, "--"), value(parts, 4, "--"), parseLong(value(parts, 5, "0"), 0),
                    value(parts, 6, ""));
            case "SELLER_STATS" -> sc.updateSellerStats((int) parseLong(value(parts, 1, "0"), 0),
                    parseLong(value(parts, 2, "0"), 0));
            case "APPROVED" -> sc.onProductApproved(value(parts, 1, ""));
            case "TIME" -> sc.onTimeUpdate(value(parts, 1, ""), (int) parseLong(value(parts, 2, "0"), 0));
            case "PRICE_UPDATE" -> sc.onPriceUpdated(value(parts, 1, "--"), parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--"));
            case "REJECT" -> sc.onProductRemoved(value(parts, 1, ""));
            case "ORDER_UPDATE" -> sc.onOrderUpdated(value(parts, 1, "--"), value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"), value(parts, 4, "AWAITING_PAYMENT"));
            default -> {
            }
        }
    }

    private void handleBidder(BidderController bc, String type, String[] parts) {
        switch (type) {
            case "ADD" -> {
                String name = value(parts, 1, "Sản phẩm");
                String price = value(parts, 2, "0");
                String time = value(parts, 3, "0");
                String image = value(parts, 4, "");
                boolean approved = "TRUE".equals(value(parts, 5, "FALSE"));
                String start = value(parts, 6, "--:--");
                String end = value(parts, 7, "--:--");
                long step = parseLong(value(parts, 8, "1"), 1);
                String seller = value(parts, 9, "--");
                String status = value(parts, 10, "Chờ duyệt");
                bc.onProductAdded(name, price, time, image, approved, start, end, step, seller, status);
            }
            case "APPROVED" -> bc.onProductApproved(value(parts, 1, ""));
            case "TIME" -> bc.onTimeUpdate(value(parts, 1, ""), (int) parseLong(value(parts, 2, "0"), 0));
            case "PRICE_UPDATE" -> bc.onPriceUpdated(value(parts, 1, "--"), parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--"), (int) parseLong(value(parts, 4, "0"), 0));
            case "BALANCE_UPDATE" -> bc.updateBalanceFromServer(parseLong(value(parts, parts.length >= 3 ? 2 : 1, "0"), 0));
            case "AUCTION_FINISH" -> bc.onAuctionFinished(value(parts, 1, "--"), value(parts, 2, "--"),
                    parseLong(value(parts, 5, "0"), 0), value(parts, 6, ""));
            case "VICTORY" -> bc.onVictory(value(parts, 1, "--"), parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, ""), value(parts, 4, ""));
            case "REJECT" -> bc.onProductRemoved(value(parts, 1, ""));
            case "ORDER_UPDATE" -> bc.onOrderUpdated(value(parts, 1, "--"), value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"), value(parts, 4, "AWAITING_PAYMENT"));
            case "ERROR" -> bc.onError(value(parts, 1, "Có lỗi từ máy chủ."));
            default -> {
            }
        }
    }

    private String value(String[] parts, int index, String fallback) {
        return parts.length > index ? parts[index] : fallback;
    }

    private long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
