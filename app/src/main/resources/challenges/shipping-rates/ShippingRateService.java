import org.springframework.stereotype.Component;

@Component
public class ShippingRateService {

    public int rateInCents(String zone, double kg, boolean express) {
        int r = 0;
        if (kg <= 0) throw new IllegalArgumentException("weight must be positive");
        switch (zone) {
            case "LOCAL":
                if (kg <= 1) r = 300;
                else if (kg <= 5) r = 500;
                else if (kg <= 20) r = 900;
                else r = 900 + (int) Math.ceil(kg - 20) * 40;
                break;
            case "NATIONAL":
                if (kg <= 1) r = 600;
                else if (kg <= 5) r = 1000;
                else if (kg <= 20) r = 1800;
                else r = 1800 + (int) Math.ceil(kg - 20) * 80;
                break;
            case "INTERNATIONAL":
                if (kg <= 1) r = 1500;
                else if (kg <= 5) r = 2800;
                else if (kg <= 20) r = 5200;
                else r = 5200 + (int) Math.ceil(kg - 20) * 200;
                break;
            default:
                throw new IllegalArgumentException("unknown zone " + zone);
        }
        if (express) {
            if (zone.equals("INTERNATIONAL")) {
                r = r * 2;
            } else {
                r = r + r / 2;
            }
        }
        return r;
    }
}
