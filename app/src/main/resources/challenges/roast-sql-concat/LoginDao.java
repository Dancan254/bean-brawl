@Repository
public class LoginDao {

    @Autowired
    JdbcTemplate jdbc;

    public String login(String user, String pass) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = '" + user
                + "' AND password = '" + pass + "'";
        Integer count = jdbc.queryForObject(sql, Integer.class);
        if (count > 0) {
            return "true";
        } else {
            return "false";
        }
    }
}
