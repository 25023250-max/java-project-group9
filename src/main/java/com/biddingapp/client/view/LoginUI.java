package com.biddingapp.client.view;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public class LoginUI extends Application {

    @Override
    public void start(Stage stage) {

        // ===== Title =====
        Label title = new Label("BIDDING APP");
        title.setFont(new Font("Arial", 24));

        // ===== Username Field =====
        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Username");
        txtUsername.setMaxWidth(280);

        // ===== Password Field =====
        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Password");
        txtPassword.setMaxWidth(280);

        // ===== Remember Me =====
        CheckBox rememberMe = new CheckBox("Remember me");

        // ===== Message Label =====
        Label lblMessage = new Label();

        // ===== Login Button =====
        Button btnLogin = new Button("Login");
        btnLogin.setPrefWidth(280);

        btnLogin.setOnAction(e -> {
            String username = txtUsername.getText().trim();
            String password = txtPassword.getText().trim();

            if (username.isEmpty() || password.isEmpty()) {
                lblMessage.setText("Please enter all required information.");
            } else {
                lblMessage.setText("Login successful!");
                // TODO: Call LoginController
            }
        });

        // ===== Register Button =====
        Button btnRegister = new Button("Create Account");
        btnRegister.setPrefWidth(280);

        btnRegister.setOnAction(e -> {
            try {
                new RegisterUI().start(new Stage());
                stage.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        // ===== Forgot Password =====
        Hyperlink forgotPassword = new Hyperlink("Forgot password?");

        forgotPassword.setOnAction(e -> {
            lblMessage.setText("Please contact Admin for password recovery.");
        });

        // ===== Layout =====
        VBox root = new VBox(14);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(35));

        root.getChildren().addAll(
                title,
                txtUsername,
                txtPassword,
                rememberMe,
                lblMessage,
                btnLogin,
                btnRegister,
                forgotPassword
        );

        // ===== Scene =====
        Scene scene = new Scene(root, 450, 520);

        stage.setTitle("Login");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}