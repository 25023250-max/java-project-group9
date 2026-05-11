package com.biddingapp.client.view;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import java.net.URL;

public class LoginUI extends Application {

    @Override
    public void start(Stage stage) {
        // ===== UI Elements =====
        Label title = new Label("BIDDING APP");
        title.setFont(new Font("Arial", 24));

        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Username");
        txtUsername.setMaxWidth(280);

        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Password");
        txtPassword.setMaxWidth(280);

        CheckBox rememberMe = new CheckBox("Remember me");

        Label lblMessage = new Label();
        lblMessage.setStyle("-fx-text-fill: red;");

        Button btnLogin = new Button("Login");
        btnLogin.setPrefWidth(280);

        // ===== Logic Xử lý Đăng nhập =====
        btnLogin.setOnAction(e -> {
            String username = txtUsername.getText().trim();
            String password = txtPassword.getText().trim();

            if (username.isEmpty() || password.isEmpty()) {
                lblMessage.setText("Please enter all required information.");
            } else {
                try {
                    boolean isAdmin = username.equalsIgnoreCase("admin");
                    // Chọn file FXML tương ứng
                    String fxmlFileName = isAdmin ? "Admin-View.fxml" : "Hello-View.fxml";

                    // 1. Tìm file FXML
                    URL fxmlLocation = getClass().getResource(fxmlFileName);
                    if (fxmlLocation == null) {
                        // Thử đường dẫn tuyệt đối nếu nạp tương đối thất bại
                        fxmlLocation = getClass().getResource("/com/biddingapp/client/view/" + fxmlFileName);
                    }

                    if (fxmlLocation == null) {
                        lblMessage.setText("Lỗi: Không tìm thấy file " + fxmlFileName);
                        return;
                    }

                    // 2. Nạp giao diện
                    FXMLLoader loader = new FXMLLoader(fxmlLocation);
                    Parent root = loader.load();

                    // 3. Truyền dữ liệu cho Controller (Nếu là User thường)
                    if (!isAdmin) {
                        HelloController controller = loader.getController();
                        if (controller != null) {
                            controller.setMyClientName(username);
                        }
                    }

                    // 4. Hiển thị màn hình mới
                    stage.setScene(new Scene(root));
                    stage.setTitle(isAdmin ? "Bảng Điều Khiển Admin" : "Sàn Đấu Giá - " + username);
                    stage.centerOnScreen();

                    System.out.println("Đăng nhập thành công: " + (isAdmin ? "ADMIN" : username));

                } catch (Exception ex) {
                    // In lỗi chi tiết ra Console để kiểm tra onAction hoặc fx:id
                    System.err.println("=== LỖI CẤU TRÚC FXML/CONTROLLER ===");
                    ex.printStackTrace();
                    lblMessage.setText("Lỗi nạp giao diện. Hãy kiểm tra Console!");
                }
            }
        });

        // ===== Nút Đăng ký =====
        Button btnRegister = new Button("Create Account");
        btnRegister.setPrefWidth(280);
        btnRegister.setOnAction(e -> {
            try {
                new RegisterUI().start(new Stage());
                stage.close();
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        Hyperlink forgotPassword = new Hyperlink("Forgot password?");

        // ===== Layout =====
        VBox rootVBox = new VBox(14, title, txtUsername, txtPassword, rememberMe, lblMessage, btnLogin, btnRegister, forgotPassword);
        rootVBox.setAlignment(Pos.CENTER);
        rootVBox.setPadding(new Insets(35));

        // ===== Stage Settings =====
        stage.setScene(new Scene(rootVBox, 450, 520));
        stage.setTitle("Login");
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) { launch(); }
}