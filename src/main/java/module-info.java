module com.biddingapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires java.sql; // Thêm cái này nếu sau này ông dùng Database

    // 1. Cho phép FXML truy cập vào các Controller
    opens com.biddingapp.client.controller to javafx.fxml;

    // 2. Export package chứa Launcher và các Controller
    exports com.biddingapp.client.view;

    exports com.biddingapp.client.controller;

    // 3. Export package chứa SocketClient (Rất quan trọng vì SocketClient nằm ở đây)
    exports com.biddingapp.client;

    // 4. Export package Server (Nhớ check tên folder là 'sever' hay 'server')
    // Nếu ông đã đổi tên folder thành 'server' thì dùng dòng dưới:
    exports com.biddingapp.sever;
}
