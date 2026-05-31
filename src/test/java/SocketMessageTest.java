import com.biddingapp.common.network.SocketMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SocketMessageTest {
    @Test
    void jsonProtocolPreservesDelimitersAndIds() {
        SocketMessage decoded = SocketMessage.fromJson(SocketMessage.of("BID_REQUEST",
                "auctionId", "a-123", "description", "May anh; kem tui | moi 99%").toJson());

        assertEquals("BID_REQUEST", decoded.type());
        assertEquals("a-123", decoded.value("auctionId", ""));
        assertEquals("May anh; kem tui | moi 99%", decoded.value("description", ""));
    }
}
