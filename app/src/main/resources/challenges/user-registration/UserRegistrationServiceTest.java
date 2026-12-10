import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserRegistrationServiceTest {

    private UserRegistrationService service;

    @BeforeEach
    void setUp() {
        UserRegistrationService.USERS.clear();
        service = new UserRegistrationService();
    }

    @Test
    void should_register_valid_user() {
        assertEquals("OK", service.register("Ada@Example.com ", "Secret123", "Ada", 36));
        assertEquals("Ada", service.displayName("ada@example.com"));
    }

    @Test
    void should_reject_empty_and_malformed_emails() {
        assertEquals("ERR_EMAIL_EMPTY", service.register("  ", "Secret123", "Ada", 36));
        assertEquals("ERR_EMAIL_FORMAT", service.register("ada.example.com", "Secret123", "Ada", 36));
        assertEquals("ERR_EMAIL_FORMAT", service.register("@example.com", "Secret123", "Ada", 36));
        assertEquals("ERR_EMAIL_FORMAT", service.register("ada@", "Secret123", "Ada", 36));
    }

    @Test
    void should_reject_taken_email_case_insensitively() {
        service.register("ada@example.com", "Secret123", "Ada", 36);
        assertEquals("ERR_EMAIL_TAKEN", service.register("ADA@example.com", "Secret456", "Other", 40));
    }

    @Test
    void should_reject_short_and_weak_passwords() {
        assertEquals("ERR_PASSWORD_SHORT", service.register("a@b.io", "Ab1", "A", 30));
        assertEquals("ERR_PASSWORD_SHORT", service.register("a@b.io", null, "A", 30));
        assertEquals("ERR_PASSWORD_WEAK", service.register("a@b.io", "alllowercase1", "A", 30));
        assertEquals("ERR_PASSWORD_WEAK", service.register("a@b.io", "NoDigitsHere", "A", 30));
    }

    @Test
    void should_reject_minors() {
        assertEquals("ERR_TOO_YOUNG", service.register("kid@b.io", "Secret123", "Kid", 17));
    }

    @Test
    void should_default_display_name_to_email_local_part() {
        service.register("grace@navy.mil", "Cobol1959X", " ", 85);
        assertEquals("grace", service.displayName("grace@navy.mil"));
    }

    @Test
    void should_return_null_display_name_for_unknown_user() {
        assertNull(service.displayName("nobody@nowhere.io"));
        assertNull(service.displayName(null));
    }
}
