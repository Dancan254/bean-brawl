import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class UserRegistrationService {

    public static Map<String, String[]> USERS = new HashMap<>();

    public String register(String email, String password, String name, int age) {
        String result = "";
        if (email == null || email.trim().equals("")) {
            result = "ERR_EMAIL_EMPTY";
        } else {
            if (!email.contains("@") || email.indexOf("@") == 0 || email.indexOf("@") == email.length() - 1) {
                result = "ERR_EMAIL_FORMAT";
            } else {
                if (USERS.containsKey(email.trim().toLowerCase())) {
                    result = "ERR_EMAIL_TAKEN";
                } else {
                    if (password == null || password.length() < 8) {
                        result = "ERR_PASSWORD_SHORT";
                    } else {
                        boolean d = false;
                        boolean u = false;
                        for (int i = 0; i < password.length(); i++) {
                            char ch = password.charAt(i);
                            if (Character.isDigit(ch)) d = true;
                            if (Character.isUpperCase(ch)) u = true;
                        }
                        if (d == false || u == false) {
                            result = "ERR_PASSWORD_WEAK";
                        } else {
                            if (age < 18) {
                                result = "ERR_TOO_YOUNG";
                            } else {
                                String n = name;
                                if (n == null || n.trim().equals("")) {
                                    n = email.trim().toLowerCase().substring(0, email.trim().indexOf("@"));
                                }
                                USERS.put(email.trim().toLowerCase(), new String[] {n.trim(), password, "" + age});
                                result = "OK";
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    public String displayName(String email) {
        String[] u = USERS.get(email == null ? null : email.trim().toLowerCase());
        if (u == null) {
            return null;
        }
        return u[0];
    }
}
