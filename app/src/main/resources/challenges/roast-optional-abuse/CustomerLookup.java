@Component
public class CustomerLookup {

    private static Map<String, Optional<Customer>> CACHE = new HashMap<>();

    @Autowired
    private CustomerRepository repository;

    public String tierOf(String email) {
        if (!CACHE.containsKey(email)) {
            CACHE.put(email, repository.findByEmail(email));
        }
        Optional<Customer> customer = CACHE.get(email);
        if (customer.isPresent() == true) {
            if (customer.get().getTier() == "GOLD") {
                return "Gold member: " + customer.get().getName();
            }
            return Optional.ofNullable(customer.get().getTier()).get();
        }
        return Optional.empty().toString();
    }
}
