import com.biddingapp.common.domain.auction.Auction;
import com.biddingapp.server.dao.AuctionDAO;
import com.biddingapp.server.service.BiddingService;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

public class BiddingServiceTest {

    private static class MockAuctionDAO implements AuctionDAO {
        private final Auction auction;

        private MockAuctionDAO() {
            this.auction = new Auction(
                    1,
                    1,
                    100.0,
                    10.0,
                    LocalDateTime.now().minusMinutes(1),
                    LocalDateTime.now().plusMinutes(10)
            );
            this.auction.setStatus(Auction.Status.ONGOING);
        }

        @Override
        public Auction getAuctionById(int auctionId) {
            return auctionId == 1 ? auction : null;
        }

        @Override
        public void updateAuction(Auction auction) {
            this.auction.setCurrentPrice(auction.getCurrentPrice());
            this.auction.setWinnerId(auction.getWinnerId());
            this.auction.setStatus(auction.getStatus());
            this.auction.setEndTime(auction.getEndTime());
        }
    }

    @Test
    public void testConcurrentBidding() throws InterruptedException {
        // 1. Setup Mock DAO v� Service
        MockAuctionDAO mockDAO = new MockAuctionDAO();
        // Gi? s? c� 1 c�i b�nh c? (ID = 1), gi� kh?i di?m = 100, bu?c gi� = 10
        BiddingService service = new BiddingService(mockDAO, null);

        int numberOfThreads = 100; // Gi? l?p 100 ngu?i d�ng
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);

        // 2. 100 ngu?i d�ng c�ng 1 l�c b?n Request d?t gi� 150
        for (int i = 0; i < numberOfThreads; i++) {
            final int userId = i;
            executor.submit(() -> {
                try {
                    // T?t c? c�ng c? g?ng d?t gi� 150
                    service.placeBid(userId, 1, 150.0);
                } catch (Exception e) {
                    // 99 ngu?i s? b? vang Exception (v� ngu?i d?u ti�n v�o d� d?i gi� l�n 150 r?i)
                } finally {
                    latch.countDown();
                }
            });
        }

        // Ch? c? 100 lu?ng ch?y xong
        latch.await();
        executor.shutdown();

        // 3. Ki?m tra k?t qu? (Assert)
        Auction auction = mockDAO.getAuctionById(1);

        // Gi� ch? du?c ph�p l� 150 (N?u ko c� Lock, gi� c� th? b? sai)
        assertEquals(150.0, auction.getCurrentPrice());

        // Ph?i c� d�ng 1 ngu?i chi?n th?ng du?c ghi nh?n
        assertTrue(auction.getWinnerId() >= 0 && auction.getWinnerId() < 100);
    }

    @Test
    public void twoConcurrentEqualBidsOnlyAllowOneWinner() throws InterruptedException {
        MockAuctionDAO mockDAO = new MockAuctionDAO();
        BiddingService service = new BiddingService(mockDAO, null);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        java.util.concurrent.atomic.AtomicInteger accepted = new java.util.concurrent.atomic.AtomicInteger();

        for (int userId = 1; userId <= 2; userId++) {
            int bidder = userId;
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    if (service.placeBid(bidder, 1, 150.0)) accepted.incrementAndGet();
                } catch (Exception ignored) {
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await();
        start.countDown();
        done.await();
        executor.shutdown();

        assertEquals(1, accepted.get());
        assertEquals(150.0, mockDAO.getAuctionById(1).getCurrentPrice());
    }
}
