package mundia.amine.ebankservice.exception;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException() {
        super("Solde insuffisant pour effectuer ce débit");
    }
}
