@Service
public class PaymentService {

    @Autowired
    private PaymentGateway gateway;

    @Autowired
    private OrderRepository orderRepository;

    public Receipt pay(Long orderId, String cardNumber) {
        try {
            Order order = orderRepository.findById(orderId).get();
            System.out.println("Charging card " + cardNumber + " for order " + orderId);
            Receipt receipt = gateway.charge(cardNumber, order.getTotal());
            order.setStatus("PAID");
            orderRepository.save(order);
            return receipt;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
