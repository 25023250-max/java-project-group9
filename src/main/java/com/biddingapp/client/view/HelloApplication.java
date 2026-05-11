package com.biddingapp.client.view;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Đường dẫn chuẩn trỏ tới file Login
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/com/biddingapp/client/view/Login-View.fxml"));

        try {
            Scene scene = new Scene(fxmlLoader.load());
            stage.setTitle("Hệ thống Đấu giá trực tuyến - Login");
            stage.setScene(scene);
            stage.setResizable(false);
            stage.show();

            System.out.println(">>> App đã sẵn sàng và kết nối Server.");
        } catch (IOException e) {
            System.err.println("Lỗi: Không tìm thấy file FXML. Kiểm tra lại đường dẫn trong resources!");
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}