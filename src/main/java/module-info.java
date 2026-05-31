module com.biddingapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires java.sql;
    requires java.net.http;
    requires jdk.httpserver;
    requires com.fasterxml.jackson.databind;

    // 1. Cho phép FXML truy cập vào các Controller
    opens com.biddingapp.client.controller to javafx.fxml;
    opens com.biddingapp.common.network to com.fasterxml.jackson.databind;

    // 2. Export package chứa Launcher và các Controller
    exports com.biddingapp.client.view;

    exports com.biddingapp.client.controller;

    // 3. Export package chứa SocketClient (Rất quan trọng vì SocketClient nằm ở đây)
    exports com.biddingapp.client;

    exports com.biddingapp.server;
}
