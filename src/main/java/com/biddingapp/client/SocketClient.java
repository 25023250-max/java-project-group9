package com.biddingapp.client;

import com.biddingapp.client.controller.AdminController;
import com.biddingapp.client.controller.BidderController;
import com.biddingapp.client.controller.HelloController;
import com.biddingapp.client.controller.SellerController;
import com.biddingapp.client.view.Launcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * SocketClient la lop dung chung de JavaFX giao tiep voi AuctionServer.
 *
 * Protocol hien tai la text protocol, moi message co dang:
 * COMMAND;field1;field2;field3...
 *
 * Vi du:
 * - BID_REQUEST;Iphone 15;12000000
 * - PRICE_UPDATE;Iphone 15;12500000;Nguyen Van A;3
 */
public class SocketClient {
    private static final String DELIMITER = ";";

    private static final String CMD_ADD = "ADD";
    private static final String CMD_APPROVED = "APPROVED";
    private static final String CMD_AUCTION_FINISH = "AUCTION_FINISH";
    private static final String CMD_AUTO_BID_OK = "AUTO_BID_OK";
    private static final String CMD_BALANCE_UPDATE = "BALANCE_UPDATE";
    private static final String CMD_BID_SYNC = "BID_SYNC";
    private static final String CMD_ERROR = "ERROR";
    private static final String CMD_LOGIN_SUCCESS = "LOGIN_SUCCESS";
    private static final String CMD_ORDER_UPDATE = "ORDER_UPDATE";
    private static final String CMD_PRICE_UPDATE = "PRICE_UPDATE";
    private static final String CMD_POST_PRODUCT_OK = "POST_PRODUCT_OK";
    private static final String CMD_REJECT = "REJECT";
    private static final String CMD_REGISTER_SUCCESS = "REGISTER_SUCCESS";
    private static final String CMD_SELLER_STATS = "SELLER_STATS";
    private static final String CMD_SYNC_STATS = "SYNC_STATS";
    private static final String CMD_TIME = "TIME";
    private static final String CMD_VICTORY = "VICTORY";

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

    /**
     * Gui message da format san len server.
     * Giu ten ham send(...) de cac controller hien tai khong phai sua lai.
     */
    public boolean send(String message) {
        if (!isConnected()) {
            System.err.println("[SOCKET] Chua ket noi server, khong gui duoc: " + message);
            return false;
        }

        out.println(message);
        return true;
    }

    /**
     * Cach gui de doc hon khi viet code moi.
     * Vi du: sendCommand("BID_REQUEST", productName, amount);
     */
    public boolean sendCommand(String command, Object... fields) {
        StringBuilder message = new StringBuilder(command);
        for (Object field : fields) {
            message.append(DELIMITER).append(field == null ? "" : field);
        }
        return send(message.toString());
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
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("[SOCKET] Loi khi dong ket noi: " + e.getMessage());
        }
    }

    private void listenToServer() {
        try {
            String message;
            while ((message = in.readLine()) != null) {
                handleServerMessage(message);
            }
        } catch (IOException e) {
            System.err.println("[SOCKET] Mat ket noi server: " + e.getMessage());
        } finally {
            close();
        }
    }

    private void handleServerMessage(String message) {
        if (message == null || message.isBlank()) {
            return;
        }

        String[] parts = message.split(DELIMITER, -1);
        String command = value(parts, 0, "");
        AccountResponseListener accountListener = accountResponseListener;
        if (accountListener != null) {
            switch (command) {
                case CMD_LOGIN_SUCCESS -> {
                    accountListener.onLoginSuccess(
                            value(parts, 1, ""),
                            value(parts, 2, ""),
                            value(parts, 3, "")
                    );
                    return;
                }
                case CMD_REGISTER_SUCCESS -> {
                    accountListener.onRegisterSuccess(
                            value(parts, 1, ""),
                            value(parts, 2, "")
                    );
                    return;
                }
                case CMD_ERROR -> {
                    accountListener.onAccountError(value(parts, 1, "Co loi tu may chu."));
                    return;
                }
                default -> {
                    // Realtime messages can arrive while the login or register form is open.
                }
            }
        }
        Object activeController = controller;

        if (activeController instanceof AdminController adminController) {
            handleAdmin(adminController, command, parts);
        } else if (activeController instanceof SellerController sellerController) {
            handleSeller(sellerController, command, parts);
        } else if (activeController instanceof BidderController bidderController) {
            handleBidder(bidderController, command, parts);
        } else if (activeController instanceof HelloController helloController) {
            helloController.handleServerMessage(message);
        } else {
            System.out.println("[SOCKET] Nhan message khi chua co controller: " + message);
        }
    }

    private void handleAdmin(AdminController controller, String command, String[] parts) {
        switch (command) {
            case CMD_ADD -> controller.onNewProductAdded(
                    value(parts, 1, "San pham"),
                    value(parts, 2, "0"),
                    value(parts, 3, "0"),
                    value(parts, 4, ""),
                    parseBoolean(value(parts, 5, "FALSE")),
                    parseLong(value(parts, 8, "1"), 1),
                    value(parts, 9, "Nguoi ban"),
                    value(parts, 10, "Cho duyet"),
                    parseLong(value(parts, 11, "0"), 0)
            );
            case CMD_PRICE_UPDATE -> controller.onNewBidReceived(
                    value(parts, 3, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 1, "--")
            );
            case CMD_BID_SYNC -> controller.onNewBidReceived(
                    value(parts, 3, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 1, "--")
            );
            case CMD_SYNC_STATS -> controller.syncStats(
                    parseLong(value(parts, 1, "0"), 0),
                    (int) parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_APPROVED -> controller.onProductApproved(value(parts, 1, ""));
            case CMD_TIME -> controller.onTimeUpdate(
                    value(parts, 1, ""),
                    (int) parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_REJECT -> controller.onProductRemoved(value(parts, 1, ""));
            case CMD_AUCTION_FINISH -> controller.onAuctionFinished(
                    value(parts, 1, "--"),
                    value(parts, 2, "--"),
                    value(parts, 3, "--"),
                    value(parts, 4, "--"),
                    parseLong(value(parts, 5, "0"), 0),
                    value(parts, 6, "")
            );
            case CMD_ORDER_UPDATE -> controller.onOrderUpdated(
                    value(parts, 1, "--"),
                    value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"),
                    value(parts, 4, "AWAITING_PAYMENT")
            );
            case CMD_ERROR -> controller.onServerError(value(parts, 1, "Co loi tu may chu."));
            default -> logIgnored(command);
        }
    }

    private void handleSeller(SellerController controller, String command, String[] parts) {
        switch (command) {
            case CMD_ADD -> controller.onProductAdded(
                    value(parts, 1, "San pham"),
                    value(parts, 2, "0"),
                    value(parts, 3, "0"),
                    value(parts, 4, ""),
                    parseBoolean(value(parts, 5, "FALSE")),
                    value(parts, 6, "--:--"),
                    value(parts, 7, "--:--"),
                    parseLong(value(parts, 8, "1"), 1),
                    value(parts, 9, "--"),
                    value(parts, 10, "Cho duyet"),
                    parseLong(value(parts, 11, "0"), 0)
            );
            case CMD_AUCTION_FINISH -> controller.onAuctionFinished(
                    value(parts, 1, "--"),
                    value(parts, 2, "--"),
                    value(parts, 3, "--"),
                    value(parts, 4, "--"),
                    parseLong(value(parts, 5, "0"), 0),
                    value(parts, 6, "")
            );
            case CMD_SELLER_STATS -> controller.updateSellerStats(
                    (int) parseLong(value(parts, 1, "0"), 0),
                    parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_APPROVED -> controller.onProductApproved(value(parts, 1, ""));
            case CMD_TIME -> controller.onTimeUpdate(
                    value(parts, 1, ""),
                    (int) parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_PRICE_UPDATE -> controller.onPriceUpdated(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--")
            );
            case CMD_BID_SYNC -> controller.onPriceUpdated(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--")
            );
            case CMD_REJECT -> controller.onProductRemoved(value(parts, 1, ""));
            case CMD_ORDER_UPDATE -> controller.onOrderUpdated(
                    value(parts, 1, "--"),
                    value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"),
                    value(parts, 4, "AWAITING_PAYMENT")
            );
            case CMD_POST_PRODUCT_OK -> controller.onServerNotice(
                    "May chu da nhan san pham",
                    value(parts, 1, "San pham") + " dang cho admin duyet."
            );
            case CMD_ERROR -> controller.onServerError(value(parts, 1, "Co loi tu may chu."));
            default -> logIgnored(command);
        }
    }

    private void handleBidder(BidderController controller, String command, String[] parts) {
        switch (command) {
            case CMD_ADD -> controller.onProductAdded(
                    value(parts, 1, "San pham"),
                    value(parts, 2, "0"),
                    value(parts, 3, "0"),
                    value(parts, 4, ""),
                    parseBoolean(value(parts, 5, "FALSE")),
                    value(parts, 6, "--:--"),
                    value(parts, 7, "--:--"),
                    parseLong(value(parts, 8, "1"), 1),
                    value(parts, 9, "--"),
                    value(parts, 10, "Cho duyet"),
                    parseLong(value(parts, 11, "0"), 0)
            );
            case CMD_APPROVED -> controller.onProductApproved(value(parts, 1, ""));
            case CMD_TIME -> controller.onTimeUpdate(
                    value(parts, 1, ""),
                    (int) parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_PRICE_UPDATE -> controller.onPriceUpdated(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--"),
                    (int) parseLong(value(parts, 4, "0"), 0)
            );
            case CMD_BID_SYNC -> controller.onPriceUpdated(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, "--"),
                    0
            );
            case CMD_BALANCE_UPDATE -> {
                if (isCurrentUserBalanceUpdate(parts)) {
                    controller.updateBalanceFromServer(parseLong(value(parts, parts.length >= 3 ? 2 : 1, "0"), 0));
                }
            }
            case CMD_AUCTION_FINISH -> controller.onAuctionFinished(
                    value(parts, 1, "--"),
                    value(parts, 2, "--"),
                    parseLong(value(parts, 5, "0"), 0),
                    value(parts, 6, "")
            );
            case CMD_VICTORY -> controller.onVictory(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0),
                    value(parts, 3, ""),
                    value(parts, 4, "")
            );
            case CMD_REJECT -> controller.onProductRemoved(value(parts, 1, ""));
            case CMD_ORDER_UPDATE -> controller.onOrderUpdated(
                    value(parts, 1, "--"),
                    value(parts, 2, "HELD"),
                    value(parts, 3, "WAITING"),
                    value(parts, 4, "AWAITING_PAYMENT")
            );
            case CMD_AUTO_BID_OK -> controller.onAutoBidEnabled(
                    value(parts, 1, "--"),
                    parseLong(value(parts, 2, "0"), 0)
            );
            case CMD_ERROR -> controller.onError(value(parts, 1, "Co loi tu may chu."));
            default -> logIgnored(command);
        }
    }

    private String value(String[] parts, int index, String fallback) {
        if (index < 0 || index >= parts.length || parts[index] == null || parts[index].isBlank()) {
            return fallback;
        }
        return parts[index].trim();
    }

    private boolean isCurrentUserBalanceUpdate(String[] parts) {
        if (parts.length < 3) {
            return true;
        }
        String targetUser = value(parts, 1, "");
        String currentUser = Launcher.currentUsername == null ? "" : Launcher.currentUsername.trim();
        return currentUser.isBlank() || targetUser.equalsIgnoreCase(currentUser);
    }

    private boolean parseBoolean(String value) {
        return "TRUE".equalsIgnoreCase(value) || "YES".equalsIgnoreCase(value) || "1".equals(value);
    }

    private long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void logIgnored(String command) {
        if (!command.isBlank()) {
            System.out.println("[SOCKET] Bo qua lenh chua xu ly o man hinh nay: " + command);
        }
    }
}
