package com.biddingapp.client.controller;

import com.biddingapp.client.view.Launcher;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class RegisterController {

    @FXML private TextField txtFullName, txtEmail, txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private ComboBox<String> cbRole;
    @FXML private Button btnRegister;

    // Hàm này tự động chạy khi giao diện được nạp lên
    @FXML
    public void initialize() {
        // Thêm các lựa chọn vào ComboBox Role
        cbRole.setItems(FXCollections.observableArrayList("Bidder", "Seller"));
    }

    @FXML
    private void onRegisterClick() {
        // 1. Lấy dữ liệu từ các ô nhập
        String fullName = txtFullName.getText().trim();
        String email = txtEmail.getText().trim();
        String user = txtUsername.getText().trim();
        String pass = txtPassword.getText().trim();
        String role = cbRole.getValue();

        // 2. Validate đầy đủ thông tin
        if (user.isEmpty() || pass.isEmpty() || fullName.isEmpty() || role == null) {
            showAlert("Thông báo", "Vui lòng điền đủ thông tin!");
            return;
        }

        // 3. Gửi thông tin đăng ký lên Server
        if (Launcher.socketClient != null) {
            Launcher.socketClient.send("REGISTER;" + user + ";" + pass + ";" + fullName + ";" + email + ";" + role);
        }

        System.out.println("Đăng ký thành công cho: " + user + " với vai trò: " + role);

        // 4. Đăng ký xong thì tự động chuyển về trang Login
        switchToLogin();
    }

    @FXML
    private void onLoginClick() {
        switchToLogin();
    }

    private void switchToLogin() {
        try {
            // Đường dẫn đúng — file FXML nằm trực tiếp trong thư mục view, KHÔNG có /fxml/
            String path = "/com/biddingapp/client/view/Login-View.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent root = loader.load();

            Stage stage = (Stage) btnRegister.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Đăng nhập");
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Lỗi", "Không thể chuyển về trang đăng nhập!");
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}