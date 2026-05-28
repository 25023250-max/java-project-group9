package com.biddingapp.client.controller;

import com.biddingapp.client.view.Launcher;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Screen;
import javafx.stage.Stage;
import java.io.IOException;

public class LoginController {

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnLogin;

    @FXML
    private void onLoginButtonClick() {
        String user = txtUsername.getText().trim();
        String pass = txtPassword.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showAlert("Thông báo", "Vui lòng nhập tài khoản và mật khẩu!");
            return;
        }

        // TODO: Sau này gửi LOGIN;user;pass lên Server và nhận role thực sự
        // Hiện tại dùng logic phân quyền tạm theo tên đăng nhập
        String role;
        if (user.equalsIgnoreCase("admin")) {
            role = "Admin";
        } else if (user.toLowerCase().contains("seller")) {
            role = "Seller";
        } else {
            role = "Bidder";
        }

        Launcher.currentUsername = user;
        Launcher.currentRole = role;
        navigateToDashboard(role, user);
    }

    private void navigateToDashboard(String role, String username) {
        try {
            String fxmlFile;
            String title;

            switch (role) {
                case "Admin":
                    fxmlFile = "Admin-View.fxml";
                    title = "Quản trị hệ thống";
                    break;
                case "Seller":
                    fxmlFile = "Seller-View.fxml";
                    title = "Kênh Người Bán";
                    break;
                default:
                    fxmlFile = "Bidder-View.fxml";
                    title = "Kênh Người Mua";
                    break;
            }

            // Đường dẫn đến file FXML
            String path = "/com/biddingapp/client/view/" + fxmlFile;
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent root = loader.load();

            // --- ĐOẠN CẬP NHẬT QUAN TRỌNG ---
            // 1. Lấy controller của màn hình vừa load xong
            Object controller = loader.getController();

            // 2. Đưa controller mới cho SocketClient để nó biết nơi gửi tin nhắn về
            if (Launcher.socketClient != null) {
                Launcher.socketClient.setController(controller);

                // 3. Gửi thông tin đăng nhập lên Server để định danh (dùng ; thống nhất)
                Launcher.socketClient.send("USER;" + username);
            }
            // -------------------------------

            Stage stage = (Stage) btnLogin.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle(title + " - " + username);
            stage.setResizable(true);
            fitStageToScreen(stage, 1180, 760);
            stage.centerOnScreen();
            stage.show();

            System.out.println("Đăng nhập thành công! Vai trò: " + role);

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Lỗi hệ thống", "Không tìm thấy file FXML!\nĐường dẫn: /com/biddingapp/client/view/" + role + "-View.fxml");
        }
    }

    @FXML
    private void onRegisterClick() {
        try {
            String path = "/com/biddingapp/client/view/Register-View.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent root = loader.load();
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Đăng ký tài khoản");
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void fitStageToScreen(Stage stage, double preferredWidth, double preferredHeight) {
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double width = Math.min(preferredWidth, bounds.getWidth() * 0.92);
        double height = Math.min(preferredHeight, bounds.getHeight() * 0.92);

        stage.setMinWidth(Math.min(980, width));
        stage.setMinHeight(Math.min(640, height));
        stage.setWidth(width);
        stage.setHeight(height);
    }
}
