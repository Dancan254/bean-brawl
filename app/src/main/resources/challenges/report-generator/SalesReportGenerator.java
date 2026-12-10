import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class SalesReportGenerator {

    // each sale is "region;rep;amount"
    public String generate(List<String> sales) {
        StringBuffer sb = new StringBuffer();
        List<String> regions = new ArrayList<String>();
        List<Double> totals = new ArrayList<Double>();
        List<Integer> counts = new ArrayList<Integer>();
        int bad = 0;
        for (int i = 0; i < sales.size(); i++) {
            String s = sales.get(i);
            String[] p = s == null ? new String[0] : s.split(";");
            if (p.length != 3) { bad++; continue; }
            double a;
            try { a = Double.parseDouble(p[2].trim()); } catch (Exception e) { bad++; continue; }
            if (a < 0) { bad++; continue; }
            String reg = p[0].trim().toUpperCase();
            int idx = -1;
            for (int j = 0; j < regions.size(); j++) { if (regions.get(j).equals(reg)) idx = j; }
            if (idx == -1) { regions.add(reg); totals.add(a); counts.add(1); }
            else { totals.set(idx, totals.get(idx) + a); counts.set(idx, counts.get(idx) + 1); }
        }
        // sort regions by total desc, then name
        for (int i = 0; i < regions.size(); i++) {
            for (int j = i + 1; j < regions.size(); j++) {
                boolean swap = totals.get(j) > totals.get(i)
                        || (totals.get(j).equals(totals.get(i)) && regions.get(j).compareTo(regions.get(i)) < 0);
                if (swap) {
                    String tr = regions.get(i); regions.set(i, regions.get(j)); regions.set(j, tr);
                    Double tt = totals.get(i); totals.set(i, totals.get(j)); totals.set(j, tt);
                    Integer tc = counts.get(i); counts.set(i, counts.get(j)); counts.set(j, tc);
                }
            }
        }
        double grand = 0;
        sb.append("SALES REPORT\n");
        for (int i = 0; i < regions.size(); i++) {
            sb.append(regions.get(i)).append(": ").append(String.format("%.2f", totals.get(i)))
              .append(" (").append(counts.get(i)).append(counts.get(i) == 1 ? " sale" : " sales").append(")\n");
            grand += totals.get(i);
        }
        sb.append("TOTAL: ").append(String.format("%.2f", grand)).append("\n");
        if (bad > 0) sb.append("SKIPPED: ").append(bad).append("\n");
        return sb.toString();
    }
}
