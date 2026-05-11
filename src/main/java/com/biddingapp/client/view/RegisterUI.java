package com.biddingapp.client.view;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public class RegisterUI extends Application {

    @Override
    public void start(Stage stage) {

        // ===== Title =====
        Label title = new Label("CREATE ACCOUNT");
        title.setFont(new Font("Arial", 24));

        // ===== Full Name =====
        TextField txtFullName = new TextField();
        txtFullName.setPromptText("Full Name");
        txtFullName.setMaxWidth(300);

        // ===== Username =====
        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Username");
        txtUsername.setMaxWidth(300);

        // ===== Email =====
        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Email");
        txtEmail.setMaxWidth(300);

        // ===== Password =====
        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Password");
        txtPassword.setMaxWidth(300);

        // ===== Confirm Password =====
        PasswordField txtConfirmPassword = new PasswordField();
        txtConfirmPassword.setPromptText("Confirm Password");
        txtConfirmPassword.setMaxWidth(300);

        // ===== Role Selection =====
        ComboBox<String> cboRole = new ComboBox<>();
        cboRole.getItems().addAll("Bidder", "Seller", "Admin");
        cboRole.setPromptText("Select Role");
        cboRole.setMaxWidth(300);

        // ===== Message Label =====
        Label lblMessage = new Label();

        // ===== Register Button =====
        Button btnRegister = new Button("Register");
        btnRegister.setPrefWidth(300);

        btnRegister.setOnAction(e -> {

            String fullName = txtFullName.getText().trim();
            String username = txtUsername.getText().trim();
            String email = txtEmail.getText().trim();
            String password = txtPassword.getText().trim();
            String confirm = txtConfirmPassword.getText().trim();

            if (fullName.isEmpty() || username.isEmpty() || email.isEmpty()
                    || password.isEmpty() || confirm.isEmpty()
                    || cboRole.getValue() == null) {

                lblMessage.setText("Please fill in all required fields.");

            } else if (!password.equals(confirm)) {

                lblMessage.setText("Passwords do not match.");

            } else {

                lblMessage.setText("Registration successful!");
                // TODO: Call RegisterController
            }
        });

        // ===== Back to Login =====

        Button btnBack = new Button("Already have an account? Login");
        btnBack.setPrefWidth(300);

        btnBack.setOnAction(e -> {
            try {
                new LoginUI().start(new Stage());
                stage.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        // ===== Layout =====
        VBox root = new VBox(12);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));

        root.getChildren().addAll(
                title,
                txtFullName,
                txtUsername,
                txtEmail,
                txtPassword,
                txtConfirmPassword,
                cboRole,
                lblMessage,
                btnRegister,
                btnBack
        );

        // ===== Scene =====
        Scene scene = new Scene(root, 450, 650);

        stage.setTitle("Register");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}