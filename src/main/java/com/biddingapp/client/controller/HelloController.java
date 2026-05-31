package com.biddingapp.client.controller;

import com.biddingapp.client.viewmodel.ProductTableItem;
import com.biddingapp.common.network.SocketMessage;

import com.biddingapp.client.view.Launcher;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.media.AudioClip;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import java.io.*;
import java.net.URL;
import java.util.ResourceBundle;

public class HelloController implements Initializable {

    @FXML private TextField txtName, txtPrice, txtTime, txtBidAmount;
    @FXML private Button btnPlaceBid;
    @FXML private TableView<ProductTableItem> auctionTable;
    @FXML private TableColumn<ProductTableItem, String> colName, colPrice, colTime, colImage;
    @FXML private ListView<String> lvHistory;

    private ObservableList<String> historyList = FXCollections.observableArrayList();
    private ObservableList<ProductTableItem> productList = FXCollections.observableArrayList();

    private String selectedImagePath = "no-image";

    private AudioClip bidSound;
    private AudioClip winSound;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        auctionTable.setItems(productList);
        if (lvHistory != null) {
            lvHistory.setItems(historyList);
            setupHistoryCellFactory();
        }
        setupTableColumns();
        loadSounds();

        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            for (ProductTableItem p : productList) {
                p.tick();
            }
            auctionTable.refresh();
        }));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();

        auctionTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                txtBidAmount.setText(newValue.getPrice());
                // Nút đấu giá chỉ bật khi sản phẩm đã được duyệt và còn thời gian
                btnPlaceBid.setDisable(!newValue.isApproved() || newValue.getRemainingSeconds() <= 0);
            }
        });

        // Đăng ký controller này với SocketClient dùng chung
        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }
    }

    private void setupTableColumns() {
        colImage.setCellValueFactory(c -> c.getValue().imagePathProperty());
        colImage.setCellFactory(column -> new TableCell<>() {
            private final ImageView iv = new ImageView();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.equals("no-image")) {
                    setGraphic(null);
                } else {
                    try {
                        Image img = new Image(item, 50, 50, true, true);
                        iv.setImage(img);
                        setGraphic(iv);
                    } catch (Exception e) {
                        setGraphic(null);
                    }
                }
            }
        });

        colName.setCellValueFactory(c -> c.getValue().nameProperty());
        colPrice.setCellValueFactory(c -> c.getValue().priceProperty());
        colTime.setCellValueFactory(c -> c.getValue().timeProperty());
    }

    /**
     * Xử lý tin nhắn từ Server thông qua SocketClient.
     * Được gọi bởi SocketClient khi controller này đang active.
     * Delimiter thống nhất dùng dấu ";" cho toàn bộ giao thức.
     */
    public void handleServerMessage(SocketMessage message) {
        Platform.runLater(() -> {
            String cmd = message.type();
            switch (cmd) {
                case "TIME":
                    for (ProductTableItem p : productList) {
                        if (p.getName().equals(message.value("productName", ""))) {
                            p.setRemainingSeconds(message.intValue("remainingSeconds", 0));
                            break;
                        }
                    }
                    break;

                case "ADD":
                    boolean exists = productList.stream().anyMatch(p -> p.getName().equals(message.value("productName", "")));
                    if (!exists) {
                        String img = message.value("imageUrl", "no-image");
                        ProductTableItem p = new ProductTableItem(message.value("productName", ""), img,
                                message.value("price", "0"), message.value("remainingSeconds", "0"));
                        p.setApproved(message.booleanValue("approved"));
                        productList.add(p);
                    }
                    break;

                case "APPROVED": // Khi Admin duyệt hàng
                    String approvedName = message.value("productName", "");
                    for (ProductTableItem p : productList) {
                        if (p.getName().equals(approvedName)) {
                            p.setApproved(true);
                            break;
                        }
                    }
                    break;

                case "UPDATE_PRICE":
                case "PRICE_UPDATE":
                    for (ProductTableItem p : productList) {
                        if (p.getName().equals(message.value("productName", ""))) {
                            p.setCurrentPrice(message.value("amount", "0"));
                            if (bidSound != null) bidSound.play();
                            break;
                        }
                    }
                    break;

                case "HIS":
                    historyList.add(0, message.value("historyType", "") + "|" + message.value("content", "")
                            + "|" + message.value("time", ""));
                    if ("WIN".equals(message.value("historyType", "")) && winSound != null) winSound.play();
                    break;

                case "DELETE":
                case "REJECT":
                    productList.removeIf(p -> p.getName().equals(message.value("productName", "")));
                    break;

                case "VICTORY":
                    // Xử lý thông báo chiến thắng nếu cần
                    break;
            }
            auctionTable.refresh();
        });
    }

    @FXML
    protected void onAddProduct() {
        String name = txtName.getText().trim();
        String price = txtPrice.getText().trim();
        String timeStr = txtTime.getText().trim();

        if (name.isEmpty() || price.isEmpty() || timeStr.isEmpty()) {
            showAlert("Thông báo", "Vui lòng nhập đủ tên, giá và thời gian!", Alert.AlertType.WARNING);
            return;
        }

        // Validate giá phải là số
        try {
            Double.parseDouble(price);
        } catch (NumberFormatException e) {
            showAlert("Lỗi", "Giá khởi điểm phải là số!", Alert.AlertType.ERROR);
            return;
        }

        if (Launcher.socketClient != null) {
            ProductTableItem temp = new ProductTableItem(name, selectedImagePath, price, timeStr);
            String totalSeconds = String.valueOf(temp.getRemainingSeconds());

            // Gửi lệnh lên server qua SocketClient dùng chung, delimiter ";"
            Launcher.socketClient.sendCommand("POST_PRODUCT", "productName", name, "price", price,
                    "bidStep", 1, "durationMinutes", Math.max(Integer.parseInt(totalSeconds) / 60, 1),
                    "imageUrl", selectedImagePath, "buyNowPrice", "");

            txtName.clear();
            txtPrice.clear();
            txtTime.clear();
            selectedImagePath = "no-image";
        } else {
            showAlert("Lỗi", "Chưa kết nối đến Server!", Alert.AlertType.ERROR);
        }
    }

    @FXML
    protected void onPlaceBidClick() {
        ProductTableItem selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Thông báo", "Vui lòng chọn sản phẩm để đấu giá!", Alert.AlertType.WARNING);
            return;
        }

        if (!selected.isApproved()) {
            showAlert("Thông báo", "Sản phẩm này chưa được duyệt, chưa thể đấu giá!", Alert.AlertType.WARNING);
            return;
        }

        if (selected.getRemainingSeconds() <= 0) {
            showAlert("Thông báo", "Sản phẩm đã kết thúc đấu giá!", Alert.AlertType.WARNING);
            return;
        }

        String bidStr = txtBidAmount.getText().trim();
        if (bidStr.isEmpty()) {
            showAlert("Thông báo", "Vui lòng nhập số tiền đấu giá!", Alert.AlertType.WARNING);
            return;
        }

        try {
            double bidVal = Double.parseDouble(bidStr);
            double currentVal = Double.parseDouble(selected.getPrice().replaceAll("[^0-9.]", ""));

            if (bidVal > currentVal) {
                // Gửi qua SocketClient dùng chung, delimiter ";"
                showAlert("Lỗi", "Màn hình cũ không hỗ trợ đặt giá theo ID. Vui lòng đăng nhập lại.", Alert.AlertType.ERROR);
            } else {
                showAlert("Lỗi", "Giá trả phải cao hơn giá hiện tại!", Alert.AlertType.ERROR);
            }
        } catch (NumberFormatException e) {
            showAlert("Lỗi", "Vui lòng nhập con số hợp lệ!", Alert.AlertType.ERROR);
        }
    }

    @FXML
    protected void onChooseImage() {
        FileChooser fileChooser = new FileChooser();
        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            selectedImagePath = file.toURI().toString();
        }
    }

    @FXML
    protected void onReloadProducts() {
        // Xóa danh sách cũ
        productList.clear();
        historyList.clear();
        auctionTable.refresh();

        // Gửi lệnh RELOAD lên Server để nhận lại tất cả sản phẩm
        if (Launcher.socketClient != null) {
            Launcher.socketClient.sendCommand("RELOAD");
        }

        showAlert("Thông báo", "Đang tải lại danh sách sản phẩm...", Alert.AlertType.INFORMATION);
    }

    @FXML
    protected void onLeaveClick() {
        Platform.exit();
        System.exit(0);
    }

    private void loadSounds() {
        try {
            winSound = new AudioClip(getClass().getResource("/sounds/win.mp3").toExternalForm());
            bidSound = new AudioClip(getClass().getResource("/sounds/bid.mp3").toExternalForm());
        } catch (Exception e) {
            System.err.println("Không tìm thấy file âm thanh.");
        }
    }

    private void setupHistoryCellFactory() {
        lvHistory.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    // HIS cell format nội bộ: TYPE|content|time (dùng | để tách trong cell)
                    String[] data = item.split("\\|");
                    if (data.length < 3) {
                        setGraphic(new Label(item));
                        return;
                    }

                    String type = data[0];
                    String content = data[1];
                    String time = data[2];

                    Label icon = new Label();
                    Label lblContent = new Label(content);
                    Label lblTime = new Label(time);

                    if (type.equals("NEW")) {
                        icon.setText("★");
                        icon.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-padding: 2 6; -fx-background-radius: 5;");
                    } else if (type.equals("BID")) {
                        icon.setText("⚡");
                        icon.setStyle("-fx-background-color: #e67e22; -fx-text-fill: white; -fx-padding: 2 6; -fx-background-radius: 5;");
                    } else if (type.equals("WIN")) {
                        icon.setText("🏆");
                        icon.setStyle("-fx-background-color: #f1c40f; -fx-text-fill: black; -fx-padding: 2 6; -fx-background-radius: 5;");
                    } else {
                        icon.setText("i");
                        icon.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 5;");
                    }

                    lblContent.setStyle("-fx-font-size: 13px; -fx-font-weight: 500;");
                    lblTime.setStyle("-fx-text-fill: #95a5a6; -fx-font-size: 11px;");

                    HBox hbox = new HBox(10);
                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    hbox.getChildren().addAll(icon, lblContent, spacer, lblTime);
                    hbox.setAlignment(Pos.CENTER_LEFT);
                    hbox.setPadding(new javafx.geometry.Insets(5, 10, 5, 10));

                    setGraphic(hbox);
                }
            }
        });
    }

    private void showAlert(String t, String c, Alert.AlertType type) {
        Alert a = new Alert(type);
        a.setTitle(t);
        a.setContentText(c);
        a.show();
    }
}
