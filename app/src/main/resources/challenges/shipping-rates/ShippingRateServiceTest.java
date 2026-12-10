import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShippingRateServiceTest {

    private final ShippingRateService service = new ShippingRateService();

    @Test
    void should_price_local_brackets() {
        assertEquals(300, service.rateInCents("LOCAL", 1, false));
        assertEquals(500, service.rateInCents("LOCAL", 4.5, false));
        assertEquals(900, service.rateInCents("LOCAL", 20, false));
        assertEquals(980, service.rateInCents("LOCAL", 21.2, false));
    }

    @Test
    void should_price_national_brackets() {
        assertEquals(600, service.rateInCents("NATIONAL", 0.2, false));
        assertEquals(1800, service.rateInCents("NATIONAL", 6, false));
        assertEquals(2040, service.rateInCents("NATIONAL", 23, false));
    }

    @Test
    void should_price_international_brackets() {
        assertEquals(2800, service.rateInCents("INTERNATIONAL", 5, false));
        assertEquals(5400, service.rateInCents("INTERNATIONAL", 20.5, false));
    }

    @Test
    void should_add_half_for_domestic_express() {
        assertEquals(450, service.rateInCents("LOCAL", 1, true));
        assertEquals(1500, service.rateInCents("NATIONAL", 3, true));
    }

    @Test
    void should_double_international_express() {
        assertEquals(3000, service.rateInCents("INTERNATIONAL", 1, true));
    }

    @Test
    void should_reject_unknown_zone_and_non_positive_weight() {
        assertThrows(IllegalArgumentException.class, () -> service.rateInCents("MARS", 1, false));
        assertThrows(IllegalArgumentException.class, () -> service.rateInCents("LOCAL", 0, false));
    }
}
