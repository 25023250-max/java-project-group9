package com.biddingapp.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import java.text.NumberFormat;
import java.util.Locale;

public class AdminController {

    // --- CÁC THÀNH PHẦN ĐIỀU HƯỚNG ---
    @FXML private VBox paneDashboard, paneUserMgmt, paneProductMgmt;
    @FXML private Button btnDashboard, btnUserMgmt, btnProductMgmt;

    // --- CÁC THÀNH PHẦN DASHBOARD ---
    @FXML private Label lblRevenue, lblUserCount;
    @FXML private BarChart<String, Number> auctionChart;

    // --- QUẢN LÝ NGƯỜI DÙNG & SẢN PHẨM ---
    @FXML private TableView<?> userTable; // Bảng người dùng
    @FXML private TableView<?> productTable; // Bảng sản phẩm
    @FXML private ImageView imgProductDetail; // Ảnh chi tiết sản phẩm
    @FXML private ListView<String> listBidders; // Nhật ký đặt giá
    @FXML private Label lblWinnerName, lblWinnerPrice; // Thông tin thắng cuộc

    @FXML
    public void initialize() {
        // Mặc định hiện Dashboard khi mới vào
        showDashboard();

        // Đăng ký Controller này với SocketClient để nhận dữ liệu từ Server
        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }
    }

    // --- HÀM XỬ LÝ LOGIC TỪ SERVER GỬI VỀ ---

    public void onNewProductAdded(String productName) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Thông báo hệ thống");
            alert.setHeaderText("Có sản phẩm mới cần duyệt!");
            alert.setContentText("Sản phẩm: " + productName);
            alert.show();

            listBidders.getItems().add(0, "[HÀNG MỚI] " + productName + " đang chờ phê duyệt.");
        });
    }

    public void onNewBidReceived(String bidder, long amount, String product) {
        Platform.runLater(() -> {
            listBidders.getItems().add(0, bidder + " trả " + formatPrice(amount) + " cho " + product);
            lblWinnerName.setText(bidder);
            lblWinnerPrice.setText(formatPrice(amount));
        });
    }

    public void syncStats(long revenue, int users) {
        Platform.runLater(() -> {
            lblRevenue.setText(formatPrice(revenue));
            lblUserCount.setText(String.valueOf(users));
        });
    }

    // --- HÀM XỬ LÝ SỰ KIỆN TỪ GIAO DIỆN (FXML) ---

    @FXML
    private void onApproveProduct() {
        // Gửi lệnh duyệt lên Server (Ở đây ông có thể lấy tên từ dòng được chọn trong TableView)
        Launcher.socketClient.send("APPROVE;Tên_Sản_Phẩm_Cần_Duyệt");
        showAlert("Thành công", "Đã gửi lệnh phê duyệt sản phẩm!");
    }

    @FXML
    private void onCancelAuction() {
        // Lệnh hủy phiên đấu giá khi có vi phạm
        showAlert("Thông báo", "Đã gửi yêu cầu dừng phiên đấu giá.");
    }

    @FXML
    private void onLogoutClick() {
        // Thoát hoặc quay về màn hình đăng nhập
        System.exit(0);
    }

    // --- ĐIỀU HƯỚNG TRANG (SWITCH PANE) ---

    @FXML
    private void showDashboard() {
        switchPage(paneDashboard, btnDashboard);
    }

    @FXML
    private void showUserMgmt() {
        switchPage(paneUserMgmt, btnUserMgmt);
    }

    @FXML
    private void showProductMgmt() {
        switchPage(paneProductMgmt, btnProductMgmt);
    }

    private void switchPage(VBox targetPane, Button targetButton) {
        // Ẩn tất cả các Pane
        paneDashboard.setVisible(false);
        paneUserMgmt.setVisible(false);
        paneProductMgmt.setVisible(false);

        // Hiện Pane được chọn
        targetPane.setVisible(true);

        // Reset màu nút (Tùy chọn để giao diện chuyên nghiệp hơn)
        btnDashboard.setStyle("-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        btnUserMgmt.setStyle("-fx-background-color: transparent; -fx-text-fill: #94a3b8;");
        btnProductMgmt.setStyle("-fx-background-color: transparent; -fx-text-fill: #94a3b8;");

        targetButton.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white;");
    }

    private String formatPrice(long price) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(price) + " VNĐ";
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.show();
    }
}