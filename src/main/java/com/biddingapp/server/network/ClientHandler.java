package com.biddingapp.server.network;

import com.biddingapp.common.dto.MessageDTO;
import com.biddingapp.server.MainServer;
import com.biddingapp.server.service.BiddingService;

// Import các class thật của Thành viên 3 (Bạn kiểm tra lại đường dẫn package cho chuẩn nhé)
import com.biddingapp.common.domain.auction.Auction;
import com.biddingapp.common.domain.account.User;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * ClientHandler: Lễ tân phục vụ riêng cho từng Client.
 * Chạy trên một Thread riêng biệt để không làm đơ Server.
 */
public class ClientHandler implements Runnable {
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    // Hàm dùng để gửi tin nhắn trả về cho riêng Client này
    public void sendMessage(MessageDTO message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Lỗi khi gửi tin nhắn tới Client: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            // Mở luồng giao tiếp
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            // Đăng ký khách hàng này vào danh sách online của Sàn đấu giá
            MainServer.clients.add(this);
            System.out.println("[LỄ TÂN] Một Client mới đã kết nối. Tổng số online: " + MainServer.clients.size());

            // Vòng lặp chờ lệnh từ Giao diện (Thành viên 2) gửi lên
            while (true) {
                MessageDTO request = (MessageDTO) in.readObject();

                // --- XỬ LÝ LỆNH ĐẶT GIÁ (BID) ---
                if ("BID".equals(request.getAction())) {

                    // Thống nhất với Team: Data gửi lên là 1 mảng Object gồm [Auction, User, Số_tiền]
                    Object[] data = (Object[]) request.getData();
                    Auction currentAuction = (Auction) data[0];
                    User bidder = (User) data[1];
                    double bidAmount = (Double) data[2];

                    // Mang dữ liệu vào phòng Trọng tài (BiddingService) để xử lý Đa luồng
                    String result = BiddingService.getInstance().processBid(currentAuction, bidder, bidAmount);

                    if ("SUCCESS".equals(result)) {
                        System.out.println("[SERVER] Đặt giá thành công cho phiên: " + currentAuction.getId());

                        // Dùng LOA PHƯỜNG phát tin cho tất cả mọi người biết giá mới
                        MessageDTO updateMsg = new MessageDTO("UPDATE_PRICE", currentAuction);
                        MainServer.broadcast(updateMsg);
                    } else {
                        // Nếu lỗi (giá thấp hơn, phiên đóng...), chỉ báo lỗi cho riêng người này
                        sendMessage(new MessageDTO("BID_FAILED", result));
                    }
                }

                // TODO: Sau này bạn có thể thêm các lệnh khác như "LOGIN", "GET_ITEMS"...
                // else if ("LOGIN".equals(request.getAction())) { ... }
            }
        } catch (Exception e) {
            System.out.println("[LỄ TÂN] Một Client đã ngắt kết nối.");
        } finally {
            // Khi Client tắt App hoặc mất mạng -> Xóa khỏi sổ tay online
            MainServer.clients.remove(this);
            try {
                if (socket != null) socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}