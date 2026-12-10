import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceCalculatorTest {

    private final InvoiceCalculator calculator = new InvoiceCalculator();

    @Test
    void should_sum_price_times_quantity_when_no_customer_tier() {
        assertEquals(35.0, calculator.calc(List.of(new double[] {10, 2}, new double[] {5, 3}), null, false));
    }

    @Test
    void should_skip_null_malformed_and_zero_quantity_lines() {
        List<double[]> lines = new ArrayList<>();
        lines.add(null);
        lines.add(new double[] {99});
        lines.add(new double[] {50, 0});
        lines.add(new double[] {20, 1});
        assertEquals(20.0, calculator.calc(lines, null, false));
    }

    @Test
    void should_apply_ten_percent_when_gold_under_threshold() {
        assertEquals(90.0, calculator.calc(List.<double[]>of(new double[] {100, 1}), "GOLD", false));
    }

    @Test
    void should_apply_fifteen_percent_when_gold_over_threshold() {
        assertEquals(1700.0, calculator.calc(List.<double[]>of(new double[] {1000, 2}), "GOLD", false));
    }

    @Test
    void should_apply_silver_discounts() {
        assertEquals(95.0, calculator.calc(List.<double[]>of(new double[] {100, 1}), "SILVER", false));
        assertEquals(1800.0, calculator.calc(List.<double[]>of(new double[] {1000, 2}), "SILVER", false));
    }

    @Test
    void should_apply_two_percent_when_unknown_tier_over_threshold() {
        assertEquals(1960.0, calculator.calc(List.<double[]>of(new double[] {1000, 2}), "BRONZE", false));
        assertEquals(100.0, calculator.calc(List.<double[]>of(new double[] {100, 1}), "BRONZE", false));
    }

    @Test
    void should_add_vat_after_discount_and_round_to_cents() {
        assertEquals(104.4, calculator.calc(List.<double[]>of(new double[] {100, 1}), "GOLD", true));
        assertEquals(11.6, calculator.calc(List.<double[]>of(new double[] {3.333, 3}), null, true), 0.001);
    }
}
