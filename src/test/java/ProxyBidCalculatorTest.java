import com.biddingapp.server.service.ProxyBidCalculator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ProxyBidCalculatorTest {
    @Test
    void currentLeaderDoesNotRaiseOwnPriceWithoutCompetitor() {
        assertTrue(ProxyBidCalculator.nextBid(150, 10, "alice",
                Map.of("alice", 500L), Map.of("alice", 500L)).isEmpty());
    }

    @Test
    void firstAutoBidderStartsAtMinimumPrice() {
        ProxyBidCalculator.Decision decision = ProxyBidCalculator.nextBid(100, 10, "",
                Map.of("alice", 500L), Map.of("alice", 500L)).orElseThrow();

        assertEquals("alice", decision.bidder());
        assertEquals(110, decision.amount());
    }

    @Test
    void strongerAutoBidderPaysRunnerUpLimitPlusStep() {
        ProxyBidCalculator.Decision decision = ProxyBidCalculator.nextBid(110, 10, "alice",
                Map.of("alice", 500L, "bob", 800L), Map.of("alice", 500L, "bob", 800L)).orElseThrow();

        assertEquals("bob", decision.bidder());
        assertEquals(510, decision.amount());
    }

    @Test
    void tiedLimitsKeepCurrentLeader() {
        ProxyBidCalculator.Decision decision = ProxyBidCalculator.nextBid(110, 10, "alice",
                Map.of("alice", 500L, "bob", 500L), Map.of("alice", 500L, "bob", 500L)).orElseThrow();

        assertEquals("alice", decision.bidder());
        assertEquals(500, decision.amount());
    }
}
