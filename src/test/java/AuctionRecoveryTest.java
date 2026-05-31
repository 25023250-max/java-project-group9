import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.server.service.AuctionRecovery;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuctionRecoveryTest {
    @Test
    void activeAuctionCanBeRecoveredAfterServerRestart() {
        LocalDateTime startedAt = LocalDateTime.of(2026, 5, 31, 10, 0);
        Auction persistedAuction = new Auction("a-1", "p-1", 1_000, 1_500, 100,
                startedAt, startedAt.plusMinutes(10), DomainEnums.AuctionStatus.ACTIVE,
                null, "u-bidder", startedAt);
        List<Bid> persistedBids = List.of(
                new Bid("b-1", "a-1", "u-first", 1_200, startedAt.plusMinutes(1)),
                new Bid("b-2", "a-1", "u-bidder", 1_500, startedAt.plusMinutes(2)));

        int remainingAfterRestart = AuctionRecovery.remainingSeconds(persistedAuction, startedAt.plusMinutes(4));

        assertEquals(360, remainingAfterRestart);
        assertEquals(1_500, persistedAuction.getCurrentPrice());
        assertTrue(AuctionRecovery.leadingBid("a-1", persistedBids).isPresent());
        assertEquals("u-bidder", AuctionRecovery.leadingBid("a-1", persistedBids).orElseThrow().getBidderId());
    }
}
