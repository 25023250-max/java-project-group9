import com.biddingapp.server.persistence.AuctionSessionRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AuctionSessionRepositoryTest {
    @Test
    void newRepositoryInstanceReloadsPersistedAuctionAfterRestart() throws Exception {
        String url = databaseUrl();
        createSchema(url);
        AuctionSessionRepository beforeRestart = repository(url);
        beforeRestart.placeBid("a-1", "u-first", 150, LocalDateTime.now().plusMinutes(5));

        AuctionSessionRepository afterRestart = repository(url);
        AuctionSessionRepository.AuctionSnapshot restored = afterRestart.findAuction("a-1");

        assertEquals(150, restored.currentPrice());
        assertEquals("u-first", restored.leadingBidderId());
        assertEquals(1, afterRestart.countBids("a-1"));
    }

    @Test
    void twoConcurrentEqualBidsOnlyPersistOneBid() throws Exception {
        String url = databaseUrl();
        createSchema(url);
        AuctionSessionRepository repository = repository(url);
        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger accepted = new AtomicInteger();

        for (String bidderId : new String[] {"u-first", "u-second"}) {
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    repository.placeBid("a-1", bidderId, 150, LocalDateTime.now().plusMinutes(5));
                    accepted.incrementAndGet();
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
        assertEquals(1, repository.countBids("a-1"));
        assertEquals(150, repository.findAuction("a-1").currentPrice());
    }

    private AuctionSessionRepository repository(String url) {
        return new AuctionSessionRepository(() -> DriverManager.getConnection(url));
    }

    private String databaseUrl() {
        return "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
    }

    private void createSchema(String url) throws Exception {
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE auctions (
                        id VARCHAR(40) PRIMARY KEY,
                        current_price BIGINT NOT NULL,
                        min_step BIGINT NOT NULL,
                        status VARCHAR(40) NOT NULL,
                        leading_bidder_id VARCHAR(40),
                        end_time DATETIME NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE wallets (
                        user_id VARCHAR(40) PRIMARY KEY,
                        balance BIGINT NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE bids (
                        id VARCHAR(40) PRIMARY KEY,
                        auction_id VARCHAR(40) NOT NULL,
                        bidder_id VARCHAR(40) NOT NULL,
                        amount BIGINT NOT NULL,
                        created_at DATETIME NOT NULL
                    )
                    """);
            statement.execute("INSERT INTO auctions VALUES ('a-1', 100, 10, 'ACTIVE', NULL, CURRENT_TIMESTAMP)");
            statement.execute("INSERT INTO wallets VALUES ('u-first', 1000), ('u-second', 1000)");
        }
    }
}
