package com.biddingapp.client;

import com.biddingapp.client.controller.AdminController;
import com.biddingapp.client.controller.BidderController;
import com.biddingapp.client.controller.HelloController;
import com.biddingapp.client.controller.SellerController;
import com.biddingapp.client.view.Launcher;
import com.biddingapp.common.network.SocketMessage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class SocketClient {
    private final String host;
    private final int port;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile Object controller;
    private volatile AccountResponseListener accountResponseListener;

    public interface AccountResponseListener {
        void onLoginSuccess(String userId, String username, String role);
        void onRegisterSuccess(String username, String role);
        void onAccountError(String message);
    }

    public SocketClient(String host, int port) {
        this.host = host;
        this.port = port;
        connect();
    }

    private void connect() {
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            Thread listener = new Thread(this::listenToServer, "auction-socket-listener");
            listener.setDaemon(true);
            listener.start();
            System.out.println("[SOCKET] Da ket noi server " + host + ":" + port);
        } catch (IOException e) {
            System.err.println("[SOCKET] Khong ket noi duoc server " + host + ":" + port + " - " + e.getMessage());
        }
    }

    public boolean sendCommand(String type, Object... keyValues) {
        return send(SocketMessage.of(type, keyValues));
    }

    public boolean send(SocketMessage message) {
        if (!isConnected()) {
            System.err.println("[SOCKET] Chua ket noi server, khong gui duoc: " + message.type());
            return false;
        }
        out.println(message.toJson());
        return true;
    }

    public void setController(Object controller) {
        this.controller = controller;
    }

    public void setAccountResponseListener(AccountResponseListener listener) {
        this.accountResponseListener = listener;
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed() && out != null;
    }

    public void close() {
        try {
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("[SOCKET] Loi khi dong ket noi: " + e.getMessage());
        }
    }

    private void listenToServer() {
        try {
            String json;
            while ((json = in.readLine()) != null) {
                handleServerMessage(SocketMessage.fromJson(json));
            }
        } catch (Exception e) {
            System.err.println("[SOCKET] Mat ket noi server: " + e.getMessage());
        } finally {
            close();
        }
    }

    private void handleServerMessage(SocketMessage message) {
        AccountResponseListener accountListener = accountResponseListener;
        if (accountListener != null) {
            switch (message.type()) {
                case "LOGIN_SUCCESS" -> {
                    accountListener.onLoginSuccess(message.value("userId", ""), message.value("username", ""),
                            message.value("role", ""));
                    return;
                }
                case "REGISTER_SUCCESS" -> {
                    accountListener.onRegisterSuccess(message.value("username", ""), message.value("role", ""));
                    return;
                }
                case "ERROR" -> {
                    accountListener.onAccountError(message.value("message", "Co loi tu may chu."));
                    return;
                }
                default -> {
                    // Realtime messages may arrive before navigation completes.
                }
            }
        }

        Object activeController = controller;
        if (activeController instanceof AdminController admin) {
            handleAdmin(admin, message);
        } else if (activeController instanceof SellerController seller) {
            handleSeller(seller, message);
        } else if (activeController instanceof BidderController bidder) {
            handleBidder(bidder, message);
        } else if (activeController instanceof HelloController hello) {
            hello.handleServerMessage(message);
        } else {
            System.out.println("[SOCKET] Nhan message khi chua co controller: " + message.type());
        }
    }

    private void handleAdmin(AdminController controller, SocketMessage message) {
        switch (message.type()) {
            case "ADD" -> controller.onNewProductAdded(
                    message.value("productId", ""), message.value("auctionId", ""), message.value("productName", "San pham"),
                    message.value("price", "0"), message.value("remainingSeconds", "0"), message.value("imageUrl", ""),
                    message.booleanValue("approved"), message.longValue("bidStep", 1), message.value("seller", "Nguoi ban"),
                    message.value("status", "PENDING_APPROVAL"), message.longValue("buyNowPrice", 0),
                    message.value("categoryId", ""), message.value("categoryName", ""), message.value("description", ""),
                    message.value("condition", ""), message.value("shippingInfo", ""), message.value("buyerNote", ""));
            case "PRICE_UPDATE", "BID_SYNC" -> controller.onNewBidReceived(
                    message.value("bidder", "--"), message.longValue("amount", 0),
                    message.value("productName", "--"), realtimeKey(message));
            case "SYNC_STATS" -> controller.syncStats(message.longValue("revenue", 0), message.intValue("users", 0));
            case "APPROVED" -> controller.onProductApproved(realtimeKey(message));
            case "TIME" -> controller.onTimeUpdate(realtimeKey(message), message.value("productName", ""), message.intValue("remainingSeconds", 0));
            case "REJECT" -> controller.onProductRemoved(removalKey(message));
            case "AUCTION_FINISH" -> controller.onAuctionFinished(
                    message.value("productName", "--"), message.value("winner", "--"), message.value("phone", "--"),
                    message.value("address", "--"), message.longValue("price", 0), message.value("imageUrl", ""),
                    message.value("orderId", ""));
            case "ORDER_SYNC" -> controller.onOrderSynced(
                    message.value("orderId", ""), message.value("auctionId", ""), message.value("productName", "--"),
                    message.value("sellerId", ""), message.value("seller", "--"),
                    message.value("buyerId", ""), message.value("buyer", "--"), message.longValue("finalPrice", 0),
                    message.value("paymentStatus", "HELD"), message.value("shippingStatus", "WAITING"),
                    message.value("orderStatus", "AWAITING_PAYMENT"));
            case "ORDER_UPDATE" -> controller.onOrderUpdated(
                    message.value("productName", "--"), message.value("paymentStatus", "HELD"),
                    message.value("shippingStatus", "WAITING"), message.value("orderStatus", "AWAITING_PAYMENT"));
            case "ERROR" -> controller.onServerError(message.value("message", "Co loi tu may chu."));
            default -> logIgnored(message.type());
        }
    }

    private void handleSeller(SellerController controller, SocketMessage message) {
        switch (message.type()) {
            case "ADD" -> controller.onProductAdded(
                    message.value("productId", ""), message.value("auctionId", ""), message.value("productName", "San pham"),
                    message.value("price", "0"), message.value("remainingSeconds", "0"), message.value("imageUrl", ""),
                    message.booleanValue("approved"), message.value("startTime", "--:--"), message.value("endTime", "--:--"),
                    message.longValue("bidStep", 1), message.value("seller", "--"), message.value("status", "PENDING_APPROVAL"),
                    message.longValue("buyNowPrice", 0), message.value("categoryId", ""), message.value("categoryName", ""), message.value("description", ""),
                    message.value("condition", ""), message.value("shippingInfo", ""), message.value("buyerNote", ""));
            case "AUCTION_FINISH" -> controller.onAuctionFinished(
                    message.value("productName", "--"), message.value("winner", "--"), message.value("phone", "--"),
                    message.value("address", "--"), message.longValue("price", 0), message.value("imageUrl", ""),
                    message.value("orderId", ""));
            case "ORDER_SYNC" -> controller.onOrderSynced(
                    message.value("orderId", ""), message.value("auctionId", ""), message.value("productName", "--"),
                    message.value("sellerId", ""), message.value("seller", "--"),
                    message.value("buyerId", ""), message.value("buyer", "--"), message.longValue("finalPrice", 0),
                    message.value("paymentStatus", "HELD"), message.value("shippingStatus", "WAITING"),
                    message.value("orderStatus", "AWAITING_PAYMENT"));
            case "SELLER_STATS" -> controller.updateSellerStats(message.intValue("active", 0), message.longValue("revenue", 0));
            case "APPROVED" -> controller.onProductApproved(realtimeKey(message));
            case "TIME" -> controller.onTimeUpdate(realtimeKey(message), message.value("productName", ""), message.intValue("remainingSeconds", 0));
            case "PRICE_UPDATE", "BID_SYNC" -> controller.onPriceUpdated(
                    message.value("productName", "--"), message.longValue("amount", 0), message.value("bidder", "--"),
                    realtimeKey(message));
            case "REJECT" -> controller.onProductRemoved(removalKey(message));
            case "ORDER_UPDATE" -> controller.onOrderUpdated(
                    message.value("productName", "--"), message.value("paymentStatus", "HELD"),
                    message.value("shippingStatus", "WAITING"), message.value("orderStatus", "AWAITING_PAYMENT"));
            case "BALANCE_UPDATE" -> {
                if (isCurrentUserBalanceUpdate(message)) controller.updateBalanceFromServer(message.longValue("balance", 0));
            }
            case "POST_PRODUCT_OK" -> controller.onServerNotice("May chu da nhan san pham",
                    message.value("productName", "San pham") + " dang cho admin duyet.");
            case "ERROR" -> controller.onServerError(message.value("message", "Co loi tu may chu."));
            default -> logIgnored(message.type());
        }
    }

    private void handleBidder(BidderController controller, SocketMessage message) {
        switch (message.type()) {
            case "ADD" -> controller.onProductAdded(
                    message.value("productId", ""), message.value("auctionId", ""), message.value("productName", "San pham"),
                    message.value("price", "0"), message.value("remainingSeconds", "0"), message.value("imageUrl", ""),
                    message.booleanValue("approved"), message.value("startTime", "--:--"), message.value("endTime", "--:--"),
                    message.longValue("bidStep", 1), message.value("seller", "--"), message.value("status", "PENDING_APPROVAL"),
                    message.longValue("buyNowPrice", 0), message.value("categoryId", ""), message.value("categoryName", ""), message.value("description", ""),
                    message.value("condition", ""), message.value("shippingInfo", ""), message.value("buyerNote", ""));
            case "APPROVED" -> controller.onProductApproved(realtimeKey(message));
            case "TIME" -> controller.onTimeUpdate(realtimeKey(message), message.value("productName", ""), message.intValue("remainingSeconds", 0));
            case "PRICE_UPDATE", "BID_SYNC" -> controller.onPriceUpdated(
                    message.value("productName", "--"), message.longValue("amount", 0), message.value("bidder", "--"),
                    message.intValue("count", 0), realtimeKey(message));
            case "BALANCE_UPDATE" -> {
                if (isCurrentUserBalanceUpdate(message)) {
                    controller.updateBalanceFromServer(message.longValue("balance", 0),
                            message.value("transactionType", ""), message.longValue("amount", 0),
                            message.value("description", ""));
                }
            }
            case "AUCTION_FINISH" -> controller.onAuctionFinished(
                    message.value("productName", "--"), message.value("winner", "--"), message.longValue("price", 0),
                    message.value("imageUrl", ""), message.value("orderId", ""));
            case "ORDER_SYNC" -> controller.onOrderSynced(
                    message.value("orderId", ""), message.value("auctionId", ""), message.value("productName", "--"),
                    message.value("sellerId", ""), message.value("seller", "--"),
                    message.value("buyerId", ""), message.value("buyer", "--"), message.longValue("finalPrice", 0),
                    message.value("paymentStatus", "HELD"), message.value("shippingStatus", "WAITING"),
                    message.value("orderStatus", "AWAITING_PAYMENT"));
            case "VICTORY" -> controller.onVictory(
                    message.value("productName", "--"), message.longValue("price", 0),
                    message.value("imageUrl", ""), message.value("winner", ""));
            case "REJECT" -> controller.onProductRemoved(removalKey(message));
            case "ORDER_UPDATE" -> controller.onOrderUpdated(
                    message.value("productName", "--"), message.value("paymentStatus", "HELD"),
                    message.value("shippingStatus", "WAITING"), message.value("orderStatus", "AWAITING_PAYMENT"));
            case "AUTO_BID_OK" -> controller.onAutoBidEnabled(
                    message.value("productName", "--"), message.longValue("maxAmount", 0));
            case "ERROR" -> controller.onError(message.value("message", "Co loi tu may chu."));
            default -> logIgnored(message.type());
        }
    }

    private boolean isCurrentUserBalanceUpdate(SocketMessage message) {
        String targetUser = message.value("username", "");
        String currentUser = Launcher.currentUsername == null ? "" : Launcher.currentUsername.trim();
        return currentUser.isBlank() || targetUser.isBlank() || targetUser.equalsIgnoreCase(currentUser);
    }

    private String removalKey(SocketMessage message) {
        return realtimeKey(message);
    }

    private String realtimeKey(SocketMessage message) {
        String auctionId = message.value("auctionId", "");
        if (!auctionId.isBlank()) {
            return auctionId;
        }
        String productId = message.value("productId", "");
        if (!productId.isBlank()) {
            return productId;
        }
        return message.value("productName", "");
    }

    private void logIgnored(String command) {
        if (!command.isBlank() && !"HIS".equals(command)) {
            System.out.println("[SOCKET] Bo qua lenh chua xu ly o man hinh nay: " + command);
        }
    }
}
