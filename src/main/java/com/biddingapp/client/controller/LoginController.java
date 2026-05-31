package com.biddingapp.client.controller;

import com.biddingapp.client.SocketClient;
import com.biddingapp.client.state.ClientStateStore;
import com.biddingapp.client.view.Launcher;
import com.biddingapp.common.security.AccountValidation;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController implements SocketClient.AccountResponseListener {
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnLogin;

    @FXML
    private void onLoginButtonClick() {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();
        String validationError = AccountValidation.validateLogin(username, password);
        if (validationError != null) {
            showAlert("Thong bao", validationError);
            return;
        }

        if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
            showAlert("Loi ket noi", "Khong ket noi duoc server. Vui long chay AuctionServer truoc.");
            return;
        }

        btnLogin.setDisable(true);
        Launcher.socketClient.setAccountResponseListener(this);
        if (!Launcher.socketClient.sendCommand("LOGIN", "username", username, "password", password)) {
            btnLogin.setDisable(false);
            showAlert("Loi ket noi", "Khong gui duoc yeu cau dang nhap.");
        }
    }

    @Override
    public void onLoginSuccess(String userId, String username, String role) {
        Platform.runLater(() -> {
            Launcher.currentUserId = userId;
            Launcher.currentUsername = username;
            Launcher.currentRole = role;
            ClientStateStore.getInstance().ensureAuthenticatedUser(userId, username, role);
            Launcher.socketClient.setAccountResponseListener(null);
            navigateToDashboard(displayRole(role), username);
            btnLogin.setDisable(false);
        });
    }

    @Override
    public void onRegisterSuccess(String username, String role) {
        // Login screen does not send register requests.
    }

    @Override
    public void onAccountError(String message) {
        Platform.runLater(() -> {
            btnLogin.setDisable(false);
            showAlert("Dang nhap that bai", message);
        });
    }

    private void navigateToDashboard(String role, String username) {
        try {
            String fxmlFile;
            String title;

            switch (role) {
                case "Admin" -> {
                    fxmlFile = "Admin-View.fxml";
                    title = "Quan tri he thong";
                }
                case "Seller" -> {
                    fxmlFile = "Seller-View.fxml";
                    title = "Kenh Nguoi Ban";
                }
                default -> {
                    fxmlFile = "Bidder-View.fxml";
                    title = "Kenh Nguoi Mua";
                }
            }

            String path = "/com/biddingapp/client/view/" + fxmlFile;
            var resource = getClass().getResource(path);
            if (resource == null) {
                throw new IOException("Khong tim thay resource " + path);
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            Object controller = loader.getController();
            if (Launcher.socketClient != null) {
                Launcher.socketClient.setController(controller);
                Launcher.socketClient.sendCommand("RELOAD");
            }

            Stage stage = (Stage) btnLogin.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle(title + " - " + username);
            stage.setResizable(true);
            fitStageToScreen(stage, 1180, 760);
            stage.centerOnScreen();
            stage.show();

            System.out.println("Dang nhap thanh cong. Vai tro: " + role);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Loi he thong", "Khong mo duoc man hinh " + role + ": " + rootCauseMessage(e));
        }
    }

    @FXML
    private void onRegisterClick() {
        try {
            if (Launcher.socketClient != null) {
                Launcher.socketClient.setAccountResponseListener(null);
            }
            String path = "/com/biddingapp/client/view/Register-View.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent root = loader.load();
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Dang ky tai khoan");
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Loi he thong", "Khong mo duoc man hinh dang ky.");
        }
    }

    private String displayRole(String role) {
        if ("ADMIN".equalsIgnoreCase(role)) return "Admin";
        if ("SELLER".equalsIgnoreCase(role)) return "Seller";
        return "Bidder";
    }

    private String rootCauseMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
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
