@Service
public class TransferService {

    private final AccountRepository accounts;

    public TransferService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public void transferWithRetry(long from, long to, double amount) {
        for (int i = 0; i < 5; i++) {
            try {
                doTransfer(from, to, amount);
                return;
            } catch (Exception e) {
                try { Thread.sleep(1000); } catch (InterruptedException ignored) { }
            }
        }
    }

    @Transactional
    private void doTransfer(long from, long to, double amount) {
        Account a = accounts.findById(from).orElseThrow();
        Account b = accounts.findById(to).orElseThrow();
        a.setBalance(a.getBalance() - amount);
        accounts.save(a);
        if (b.isFrozen()) throw new RuntimeException("frozen");
        b.setBalance(b.getBalance() + amount);
        accounts.save(b);
    }
}
