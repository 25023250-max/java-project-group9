package com.biddingapp.client;

import com.biddingapp.client.view.BidderController;
import com.biddingapp.client.view.AdminController;
import com.biddingapp.client.view.SellerController;
import java.io.*;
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
        } catch (IOException e) { System.err.println("Lỗi kết nối Server!"); }
    }

    public void send(String message) { if (out != null) out.println(message); }
    public void setController(Object controller) { this.controller = controller; }

    private void listenToServer() {
        try {
            String response;
            while ((response = in.readLine()) != null) {
                String[] parts = response.split(";");
                String type = parts[0];

                if (controller instanceof AdminController) {
                    AdminController ac = (AdminController) controller;
                    switch (type) {
                        case "ADD": ac.onNewProductAdded(parts[1]); break;
                        case "PRICE_UPDATE": ac.onNewBidReceived(parts[3], Long.parseLong(parts[2]), parts[1]); break;
                        case "SYNC_STATS": ac.syncStats(Long.parseLong(parts[1]), Integer.parseInt(parts[2])); break;
                    }
                } else if (controller instanceof SellerController) {
                    SellerController sc = (SellerController) controller;
                    switch (type) {
                        case "AUCTION_FINISH": sc.onAuctionFinished(parts[1], parts[2], parts[3], parts[4], Long.parseLong(parts[5]), parts[6]); break;
                        case "SELLER_STATS": sc.updateSellerStats(Integer.parseInt(parts[1]), Long.parseLong(parts[2])); break;
                    }
                } else if (controller instanceof BidderController) {
                    BidderController bc = (BidderController) controller;
                    switch (type) {
                        case "BALANCE_UPDATE": bc.updateBalanceFromServer(Long.parseLong(parts[1])); break;
                        case "PRICE_UPDATE": bc.onPriceUpdated(parts[1], Long.parseLong(parts[2]), parts[3], Integer.parseInt(parts[4])); break;
                        case "VICTORY": bc.onVictory(parts[1], Long.parseLong(parts[2]), parts[3]); break;
                    }
                }
            }
        } catch (IOException e) { System.err.println("Mất kết nối!"); }
    }
}