import com.biddingapp.common.security.AccountValidation;
import com.biddingapp.common.security.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AccountSecurityTest {
    @Test
    public void registrationRequiresValidAccountFields() {
        assertNull(AccountValidation.validateRegistration(
                "Nguyen Van A", "nguyenvana@example.com", "nguyenvana", "secret123", "Bidder"));
        assertTrue(AccountValidation.validateRegistration(
                "A", "invalid-email", "a", "123", "Admin") != null);
    }

    @Test
    public void passwordHasherStoresAndVerifiesHash() {
        String hash = PasswordHasher.hash("secret123");

        assertNotEquals("secret123", hash);
        assertTrue(PasswordHasher.isHashed(hash));
        assertTrue(PasswordHasher.verify("secret123", hash));
        assertFalse(PasswordHasher.verify("wrong-password", hash));
    }

    @Test
    public void passwordHasherAcceptsLegacySeedPasswordForMigration() {
        assertTrue(PasswordHasher.verify("123", "123"));
        assertFalse(PasswordHasher.verify("wrong", "123"));
    }
}
