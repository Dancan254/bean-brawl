import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalesReportGeneratorTest {

    private final SalesReportGenerator generator = new SalesReportGenerator();

    @BeforeAll
    static void useStableLocale() {
        Locale.setDefault(Locale.US);
    }

    @Test
    void should_report_empty_input() {
        assertEquals("SALES REPORT\nTOTAL: 0.00\n", generator.generate(List.of()));
    }

    @Test
    void should_group_by_region_case_insensitively() {
        String report = generator.generate(List.of("east;ann;10", "EAST;bob;5.5", " west ;cy;3"));
        assertEquals("SALES REPORT\nEAST: 15.50 (2 sales)\nWEST: 3.00 (1 sale)\nTOTAL: 18.50\n", report);
    }

    @Test
    void should_sort_by_total_descending_then_name() {
        String report = generator.generate(List.of("b;x;5", "a;x;5", "c;x;9"));
        assertEquals("SALES REPORT\nC: 9.00 (1 sale)\nA: 5.00 (1 sale)\nB: 5.00 (1 sale)\nTOTAL: 19.00\n", report);
    }

    @Test
    void should_skip_malformed_negative_and_null_lines() {
        String report = generator.generate(Arrays.asList("north;a;1", "garbage", "north;a;-3", "north;a;abc", null));
        assertEquals("SALES REPORT\nNORTH: 1.00 (1 sale)\nTOTAL: 1.00\nSKIPPED: 4\n", report);
    }
}
