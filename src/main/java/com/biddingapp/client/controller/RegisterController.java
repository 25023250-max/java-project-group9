package com.biddingapp.client.controller;

import com.biddingapp.client.SocketClient;
import com.biddingapp.client.view.Launcher;
import com.biddingapp.common.security.AccountValidation;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class RegisterController implements SocketClient.AccountResponseListener {
    @FXML private TextField txtFullName;
    @FXML private TextField txtEmail;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private ComboBox<String> cbRole;
    @FXML private Button btnRegister;

    @FXML
    public void initialize() {
        cbRole.setItems(FXCollections.observableArrayList("Bidder", "Seller"));
    }

    @FXML
    private void onRegisterClick() {
        String fullName = txtFullName.getText().trim();
        String email = txtEmail.getText().trim();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();
        String role = cbRole.getValue();

        String validationError = AccountValidation.validateRegistration(fullName, email, username, password, role);
        if (validationError != null) {
            showAlert("Thong bao", validationError);
            return;
        }
        if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
            showAlert("Loi ket noi", "Khong ket noi duoc server. Vui long chay AuctionServer truoc.");
            return;
        }

        btnRegister.setDisable(true);
        Launcher.socketClient.setAccountResponseListener(this);
        if (!Launcher.socketClient.sendCommand("REGISTER", "username", username, "password", password,
                "fullName", fullName, "email", email, "role", role)) {
            btnRegister.setDisable(false);
            showAlert("Loi ket noi", "Khong gui duoc yeu cau dang ky.");
        }
    }

    @Override
    public void onLoginSuccess(String userId, String username, String role) {
        // Register screen does not send login requests.
    }

    @Override
    public void onRegisterSuccess(String username, String role) {
        Platform.runLater(() -> {
            Launcher.socketClient.setAccountResponseListener(null);
            showAlert("Dang ky thanh cong", "Tai khoan " + username + " da duoc cap nhat vao he thong.");
            switchToLogin();
        });
    }

    @Override
    public void onAccountError(String message) {
        Platform.runLater(() -> {
            btnRegister.setDisable(false);
            showAlert("Dang ky that bai", message);
        });
    }

    @FXML
    private void onLoginClick() {
        if (Launcher.socketClient != null) {
            Launcher.socketClient.setAccountResponseListener(null);
        }
        switchToLogin();
    }

    private void switchToLogin() {
        try {
            String path = "/com/biddingapp/client/view/Login-View.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent root = loader.load();

            Stage stage = (Stage) btnRegister.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Dang nhap");
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Loi", "Khong the chuyen ve trang dang nhap.");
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
