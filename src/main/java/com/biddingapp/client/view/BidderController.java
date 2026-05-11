package com.biddingapp.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import java.text.NumberFormat;
import java.util.Locale;

public class BidderController {

    @FXML private Label lblBalance, lblMarketProdName, lblMarketPrice, lblTopBidder, lblLiveBidderCount, lblWinProdName, lblWinPrice;
    @FXML private ImageView imgMarket, imgWinner;
    @FXML private VBox paneMarket, paneHistory;
    @FXML private Button btnMarket, btnHistory;
    @FXML private TextField txtBidAmount;

    private long myBalance = 0;

    @FXML
    public void initialize() {
        showMarket();
        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }
    }

    public void updateBalanceFromServer(long balance) {
        this.myBalance = balance;
        Platform.runLater(() -> lblBalance.setText(formatMoney(myBalance)));
    }

    public void onPriceUpdated(String prod, long price, String bidder, int count) {
        Platform.runLater(() -> {
            lblMarketProdName.setText(prod);
            lblMarketPrice.setText(formatMoney(price));
            lblTopBidder.setText(bidder);
            lblLiveBidderCount.setText(String.valueOf(count));
        });
    }

    public void onVictory(String prod, long price, String img) {
        Platform.runLater(() -> {
            lblWinProdName.setText(prod);
            lblWinPrice.setText(formatMoney(price));
            try {
                imgWinner.setImage(new Image(getClass().getResourceAsStream("/com/biddingapp/client/images/" + img)));
            } catch (Exception e) { System.out.println("Lỗi ảnh thắng."); }

            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Chúc mừng"); a.setContentText("Bạn đã thắng món hàng: " + prod); a.show();
        });
    }

    @FXML
    private void onPlaceBid() {
        String amount = txtBidAmount.getText();
        String prod = lblMarketProdName.getText();
        if (!amount.isEmpty() && !prod.isEmpty()) {
            Launcher.socketClient.send("BID_REQUEST;" + prod + ";" + amount);
            txtBidAmount.clear();
        }
    }

    @FXML private void onDeposit() { Launcher.socketClient.send("DEPOSIT_REQUEST;2000000"); }
    @FXML private void showMarket() { switchPage(paneMarket, btnMarket); }
    @FXML private void showHistory() { switchPage(paneHistory, btnHistory); }

    private void switchPage(VBox p, Button b) {
        paneMarket.setVisible(false); paneHistory.setVisible(false); p.setVisible(true);
    }

    private String formatMoney(long amount) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(amount) + " VNĐ";
    }
}