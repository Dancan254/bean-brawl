import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class InvoiceCalculator {

    public double calc(List<double[]> l, String c, boolean b) {
        double t = 0;
        for (int i = 0; i < l.size(); i++) {
            double[] x = l.get(i);
            if (x != null) {
                if (x.length == 2) {
                    if (x[1] > 0) {
                        t = t + (x[0] * x[1]);
                    }
                }
            }
        }
        if (c != null) {
            if (c.equals("GOLD")) {
                if (t > 1000) {
                    t = t - (t * 0.15);
                } else {
                    t = t - (t * 0.10);
                }
            } else if (c.equals("SILVER")) {
                if (t > 1000) {
                    t = t - (t * 0.10);
                } else {
                    t = t - (t * 0.05);
                }
            } else {
                if (t > 1000) {
                    t = t - (t * 0.02);
                }
            }
        }
        if (b == true) {
            t = t + (t * 0.16);
        }
        t = Math.round(t * 100.0) / 100.0;
        return t;
    }
}
