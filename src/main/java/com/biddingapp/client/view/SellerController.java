package com.biddingapp.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.text.NumberFormat;
import java.util.Locale;

public class SellerController {

    @FXML private Button btnDashboard, btnPostProduct, btnMyProducts;
    @FXML private VBox paneDashboard, panePostProduct, paneMyProducts, vboxWinnerDetail;
    @FXML private Label lblTotalRevenue, lblActiveCount, lblWinnerName, lblWinnerPhone, lblWinnerAddress, lblFinalAmount, lblImagePlaceholder;
    @FXML private TextField txtProductName, txtStartPrice, txtBidStep, txtDuration;
    @FXML private ImageView imgPreview, imgWinnerProduct;
    @FXML private LineChart<String, Number> revenueChart;

    private File selectedImageFile;
    private XYChart.Series<String, Number> revenueSeries = new XYChart.Series<>();

    @FXML
    public void initialize() {
        showDashboard();
        initChart();
        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }
    }

    @FXML
    private void onPostProductClick() {
        String name = txtProductName.getText();
        String price = txtStartPrice.getText();
        String step = txtBidStep.getText();
        String time = txtDuration.getText();

        if (name.isEmpty() || price.isEmpty() || selectedImageFile == null) {
            showAlert("Thông báo", "Vui lòng nhập đủ thông tin và chọn ảnh!");
            return;
        }

        // Gửi: POST_PRODUCT;Tên;Giá;Bước;ThờiGian;Ảnh
        String cmd = String.format("POST_PRODUCT;%s;%s;%s;%s;%s",
                name, price, step, time, selectedImageFile.getName());

        Launcher.socketClient.send(cmd);
        showAlert("Thành công", "Đã gửi sản phẩm lên sàn chờ duyệt!");
        clearForm();
    }

    public void onAuctionFinished(String prodName, String winner, String phone, String address, long amount, String img) {
        Platform.runLater(() -> {
            vboxWinnerDetail.setVisible(true);
            lblWinnerName.setText(winner);
            lblWinnerPhone.setText(phone);
            lblWinnerAddress.setText(address);
            lblFinalAmount.setText(formatMoney(amount));
            revenueSeries.getData().add(new XYChart.Data<>(prodName, amount));
        });
    }

    public void updateSellerStats(int active, long revenue) {
        Platform.runLater(() -> {
            lblActiveCount.setText(String.valueOf(active));
            lblTotalRevenue.setText(formatMoney(revenue));
        });
    }

    @FXML
    private void onChooseImageClick() {
        FileChooser fc = new FileChooser();
        File file = fc.showOpenDialog(new Stage());
        if (file != null) {
            selectedImageFile = file;
            imgPreview.setImage(new Image(file.toURI().toString()));
            lblImagePlaceholder.setVisible(false);
        }
    }

    private void initChart() {
        revenueSeries.setName("Doanh thu");
        revenueChart.getData().add(revenueSeries);
    }

    private void clearForm() {
        txtProductName.clear(); txtStartPrice.clear(); txtBidStep.clear(); txtDuration.clear();
        imgPreview.setImage(null); lblImagePlaceholder.setVisible(true); selectedImageFile = null;
    }

    @FXML private void showDashboard() { switchPage(paneDashboard, btnDashboard); }
    @FXML private void showPostProduct() { switchPage(panePostProduct, btnPostProduct); }
    @FXML private void showMyProducts() { switchPage(paneMyProducts, btnMyProducts); }

    private void switchPage(VBox target, Button btn) {
        paneDashboard.setVisible(false); panePostProduct.setVisible(false); paneMyProducts.setVisible(false);
        target.setVisible(true);
        btnDashboard.setStyle("-fx-background-color: transparent;");
        btnPostProduct.setStyle("-fx-background-color: transparent;");
        btnMyProducts.setStyle("-fx-background-color: transparent;");
        btn.setStyle("-fx-background-color: #2d3748;");
    }

    private String formatMoney(long amount) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(amount) + " VNĐ";
    }

    private void showAlert(String t, String c) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(t); a.setHeaderText(null); a.setContentText(c); a.showAndWait();
    }
}