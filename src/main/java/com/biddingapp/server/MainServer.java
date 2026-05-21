package com.biddingapp.server;

import com.biddingapp.common.dto.MessageDTO;
import com.biddingapp.server.network.ClientHandler;
import com.biddingapp.server.service.AuctionTimerService;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * MainServer: Điểm bắt đầu của hệ thống Server.
 * Do Thành viên 1 phụ trách.
 */     
public class MainServer {
    private static final int PORT = 8888;

    // 1. Danh sách Thread-safe quản lý các Client đang kết nối (Mục 10 - Concurrency)
    public static CopyOnWriteArrayList<ClientHandler> clients = new CopyOnWriteArrayList<>();

    /**
     * Gửi tin nhắn tới toàn bộ Client đang online (Mục 3 - Real-time)
     * Đây là triển khai của Observer Pattern (Mục 8)
     */
    public static void broadcast(MessageDTO message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    public static void main(String[] args) {
        // 2. Khởi động bộ đếm giờ chạy ngầm (Mục 4 - Tự động kết thúc phiên)
        // Lưu ý: Bạn cần tạo file AuctionTimerService.java trong server.service trước
        try {
            AuctionTimerService timerService = new AuctionTimerService();
            timerService.startChecking();
            System.out.println("[SERVER] Bộ đếm thời gian tự động đã khởi động.");
        } catch (Exception e) {
            System.out.println("[LỖI] Không thể khởi động TimerService.");
        }

        // 3. Khởi tạo Server Socket
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("==============================================");
            System.out.println("=== SERVER ĐẤU GIÁ ĐANG CHẠY TẠI CỔNG " + PORT + " ===");
            System.out.println("==============================================");
            System.out.println("Đang chờ các Client kết nối...");

            while (true) {
                // Chờ chấp nhận kết nối từ Client
                Socket clientSocket = serverSocket.accept();
                System.out.println("[NEW] Có Client mới: " + clientSocket.getInetAddress());

                // Tạo bộ xử lý riêng cho Client này
                ClientHandler handler = new ClientHandler(clientSocket);

                // Quan trọng: Không add vào danh sách ở đây mà hãy add trong ClientHandler.run()
                // hoặc add tại đây nếu muốn quản lý ngay lập tức
                // clients.add(handler); // (Đã được xử lý bên trong ClientHandler)

                // Chạy Thread riêng để không làm nghẽn Server (Mục 10)
                new Thread(handler).start();
            }

        } catch (Exception e) {
            System.err.println("[LỖI SERVER]: " + e.getMessage());
            e.printStackTrace();
        }
    }
}