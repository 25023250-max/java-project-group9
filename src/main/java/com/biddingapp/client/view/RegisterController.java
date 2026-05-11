package com.biddingapp.client.view;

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
        String user = txtUsername.getText();
        String role = cbRole.getValue();

        if (user.isEmpty() || role == null) {
            System.out.println("Vui lòng điền đủ thông tin!");
            return;
        }

        // 2. Chỗ này sau này ông sẽ gọi code gửi lên Server
        System.out.println("Đăng ký thành công cho: " + user + " với vai trò: " + role);

        // 3. Đăng ký xong thì tự động chuyển về trang Login
        switchToLogin();
    }

    @FXML
    private void onLoginClick() {
        try {
            String path = "/com/biddingapp/client/view/Login-View.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));

            Parent root = loader.load();
            Stage stage = (Stage) btnRegister.getScene().getWindow(); // btnRegister là cái ID nút bấm bên trang đăng ký
            stage.setScene(new Scene(root));
            stage.setTitle("Đăng nhập");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void switchToLogin() {
        try {
            // Nạp file Login-View.fxml
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/biddingapp/client/view/fxml/Login-View.fxml"));
            Parent root = loader.load();

            // Lấy Stage hiện tại và đổi Scene
            Stage stage = (Stage) btnRegister.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Đăng nhập");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}