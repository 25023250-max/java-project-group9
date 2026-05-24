package com.biddingapp.client;

import com.biddingapp.client.view.LoginUI;
import javafx.application.Application;
import javafx.stage.Stage;

public class MainClient extends Application {

    @Override   
    public void start(Stage stage) throws Exception {
        new LoginUI().start(stage);
    }

    public static void main(String[] args) {
        launch();
    }
}