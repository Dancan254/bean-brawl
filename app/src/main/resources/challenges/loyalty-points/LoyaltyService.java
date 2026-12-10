import java.util.Hashtable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoyaltyService {

    static Hashtable<String, Integer> points = new Hashtable<>();
    static Hashtable<String, String> lastPurchase = new Hashtable<>();

    // date is "yyyy-MM-dd", amount in whole euros, returns points earned
    @Transactional
    public int purchase(String customer, int amount, String date) {
        if (customer == null || amount <= 0) return 0;
        int earned = amount / 10;
        if (amount >= 200) earned = earned * 2;
        String last = lastPurchase.get(customer);
        if (last != null) {
            // returning customer within the same month gets a bonus
            if (last.substring(0, 7).equals(date.substring(0, 7))) earned = earned + 5;
        }
        if (date.substring(5, 10).equals("12-25")) earned = earned * 3;
        Integer cur = points.get(customer);
        if (cur == null) cur = 0;
        points.put(customer, cur + earned);
        if (last == null || date.compareTo(last) > 0) lastPurchase.put(customer, date);
        return earned;
    }

    public int balance(String customer) {
        Integer p = points.get(customer);
        return p == null ? 0 : p;
    }

    public boolean redeem(String customer, int cost) {
        int b = balance(customer);
        if (cost <= 0 || b < cost) return false;
        points.put(customer, b - cost);
        return true;
    }

    public static void reset() {
        points.clear();
        lastPurchase.clear();
    }
}
