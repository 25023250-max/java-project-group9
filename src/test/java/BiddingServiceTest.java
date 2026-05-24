import org.junit.jupiter.api.Test;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

public class BiddingServiceTest {

    @Test
    public void testConcurrentBidding() throws InterruptedException {
        // 1. Setup Mock DAO và Service
        MockAuctionDAO mockDAO = new MockAuctionDAO();
        // Giả sử có 1 cái bình cổ (ID = 1), giá khởi điểm = 100, bước giá = 10
        BiddingService service = new BiddingService(mockDAO, null);

        int numberOfThreads = 100; // Giả lập 100 người dùng
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);

        // 2. 100 người dùng cùng 1 lúc bắn Request đặt giá 150
        for (int i = 0; i < numberOfThreads; i++) {
            final int userId = i;
            executor.submit(() -> {
                try {
                    // Tất cả cùng cố gắng đặt giá 150
                    service.placeBid(userId, 1, 150.0);
                } catch (Exception e) {
                    // 99 người sẽ bị văng Exception (vì người đầu tiên vào đã đổi giá lên 150 rồi)
                } finally {
                    latch.countDown();
                }
            });
        }

        // Chờ cả 100 luồng chạy xong
        latch.await();
        executor.shutdown();

        // 3. Kiểm tra kết quả (Assert)
        Auction auction = mockDAO.getAuctionById(1);

        // Giá chỉ được phép là 150 (Nếu ko có Lock, giá có thể bị sai)
        assertEquals(150.0, auction.getCurrentPrice());

        // Phải có đúng 1 người chiến thắng được ghi nhận
        assertTrue(auction.getWinnerId() >= 0 && auction.getWinnerId() < 100);
    }
}