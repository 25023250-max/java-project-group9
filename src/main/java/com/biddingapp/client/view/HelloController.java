package com.biddingapp.client.view;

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
import java.net.Socket;
import java.net.URL;
import java.util.ResourceBundle;

public class HelloController implements Initializable {

    @FXML private TextField txtName, txtPrice, txtTime, txtBidAmount;
    @FXML private Button btnPlaceBid;
    @FXML private TableView<Product> auctionTable;
    @FXML private TableColumn<Product, String> colName, colPrice, colTime, colImage;
    @FXML private ListView<String> lvHistory;

    private ObservableList<String> historyList = FXCollections.observableArrayList();
    private ObservableList<Product> productList = FXCollections.observableArrayList();

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String myClientName;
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
            for (Product p : productList) {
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

    private void handleServerMessage(String message) {
        String[] parts = message.split("\\|");
        if (parts.length == 0) return;

        Platform.runLater(() -> {
            String cmd = parts[0];
            switch (cmd) {
                case "TIME":
                    for (Product p : productList) {
                        if (p.getName().equals(parts[1])) {
                            p.setRemainingSeconds(Integer.parseInt(parts[2]));
                            break;
                        }
                    }
                    break;

                case "ADD":
                    boolean exists = productList.stream().anyMatch(p -> p.getName().equals(parts[1]));
                    if (!exists) {
                        String img = (parts.length > 4) ? parts[4] : "no-image";
                        Product p = new Product(parts[1], img, parts[2], parts[3]);

                        // Nếu tin nhắn ADD từ Server có thêm tag đã duyệt (từ lịch sử cũ)
                        if (parts.length > 5 && parts[5].equals("TRUE")) {
                            p.setApproved(true);
                        } else {
                            p.setApproved(false);
                        }

                        productList.add(p);
                    }
                    break;

                case "APPROVED": // LỆNH MỚI: Khi Admin duyệt hàng
                    String approvedName = parts[1];
                    for (Product p : productList) {
                        if (p.getName().equals(approvedName)) {
                            p.setApproved(true); // Chuyển từ "Đang chờ duyệt" sang thời gian thực
                            break;
                        }
                    }
                    break;

                case "UPDATE_PRICE":
                    for (Product p : productList) {
                        if (p.getName().equals(parts[1])) {
                            p.setCurrentPrice(parts[2]);
                            if (bidSound != null) bidSound.play();
                            break;
                        }
                    }
                    break;

                case "HIS":
                    if (message.startsWith("HIS|")) {
                        String cleanMessage = message.substring(4);
                        historyList.add(0, cleanMessage);
                    }
                    if (message.contains("WIN") && winSound != null) winSound.play();
                    break;

                case "DELETE":
                case "REJECT":
                    productList.removeIf(p -> p.getName().equals(parts[1]));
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

        if (!name.isEmpty() && !timeStr.isEmpty() && out != null) {
            Product temp = new Product(name, selectedImagePath, price, timeStr);
            String totalSeconds = String.valueOf(temp.getRemainingSeconds());

            // Gửi lệnh lên server, mặc định server sẽ coi là PENDING
            out.println("ADD|" + name + "|" + price + "|" + totalSeconds + "|" + selectedImagePath);

            txtName.clear(); txtPrice.clear(); txtTime.clear();
            selectedImagePath = "no-image";
        }
    }

    @FXML
    protected void onPlaceBidClick() {
        Product selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        if (!selected.isApproved()) {
            showAlert("Thông báo", "Sản phẩm này chưa được duyệt, chưa thể đấu giá!", Alert.AlertType.WARNING);
            return;
        }

        String bidStr = txtBidAmount.getText().trim();
        if (out != null) {
            if (selected.getRemainingSeconds() <= 0) {
                showAlert("Thông báo", "Sản phẩm đã kết thúc đấu giá!", Alert.AlertType.WARNING);
                return;
            }
            try {
                double bidVal = Double.parseDouble(bidStr);
                double currentVal = Double.parseDouble(selected.getPrice().replaceAll("[^0-9.]", ""));

                if (bidVal > currentVal) {
                    out.println("BID|" + selected.getName() + "|" + bidStr);
                } else {
                    showAlert("Lỗi", "Giá trả phải cao hơn giá hiện tại!", Alert.AlertType.ERROR);
                }
            } catch (NumberFormatException e) {
                showAlert("Lỗi", "Vui lòng nhập con số hợp lệ!", Alert.AlertType.ERROR);
            }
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

    public void setMyClientName(String name) {
        this.myClientName = name;
        connectToServer();
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                socket = new Socket("localhost", 1234);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out.println("USER|" + myClientName);

                String message;
                while ((message = in.readLine()) != null) {
                    handleServerMessage(message);
                }
            } catch (IOException e) {
                System.err.println("Mất kết nối Server.");
            }
        }).start();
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