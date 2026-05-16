package com.biddingapp.client.view;

import com.biddingapp.client.SocketClient; // Đảm bảo đúng package của SocketClient ông vừa tạo

public class Launcher {
    // Biến static để dùng chung cho toàn bộ ứng dụng
    public static SocketClient socketClient;
    public static String currentUsername = "";
    public static String currentRole = "";

    public static void main(String[] args) {
        // 1. Khởi tạo kết nối đến Server ngay khi bật App
        // Thay "localhost" bằng IP của server nếu chạy khác máy, 1234 là cổng server
        socketClient = new SocketClient("localhost", 1234);

        // 2. Chạy giao diện
        HelloApplication.main(args);
    }
}
