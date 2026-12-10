import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoyaltyServiceTest {

    private final LoyaltyService service = new LoyaltyService();

    @BeforeEach
    void reset() {
        LoyaltyService.reset();
    }

    @Test
    void should_earn_one_point_per_ten_euros() {
        assertEquals(4, service.purchase("ada", 45, "2026-03-01"));
        assertEquals(4, service.balance("ada"));
    }

    @Test
    void should_double_points_for_big_purchases() {
        assertEquals(40, service.purchase("ada", 200, "2026-03-01"));
    }

    @Test
    void should_give_same_month_bonus_to_returning_customers() {
        service.purchase("ada", 50, "2026-03-01");
        assertEquals(10, service.purchase("ada", 50, "2026-03-20"));
        assertEquals(5, service.purchase("ada", 50, "2026-04-02"));
    }

    @Test
    void should_triple_points_on_christmas() {
        assertEquals(30, service.purchase("ada", 100, "2026-12-25"));
    }

    @Test
    void should_ignore_invalid_purchases() {
        assertEquals(0, service.purchase(null, 100, "2026-01-01"));
        assertEquals(0, service.purchase("ada", 0, "2026-01-01"));
        assertEquals(0, service.balance("ada"));
    }

    @Test
    void should_redeem_only_when_balance_allows() {
        service.purchase("ada", 300, "2026-05-05");
        assertTrue(service.redeem("ada", 50));
        assertEquals(10, service.balance("ada"));
        assertFalse(service.redeem("ada", 11));
        assertFalse(service.redeem("ada", 0));
    }
}
