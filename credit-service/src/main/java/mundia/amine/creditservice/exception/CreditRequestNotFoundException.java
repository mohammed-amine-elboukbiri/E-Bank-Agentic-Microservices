package mundia.amine.creditservice.exception;

public class CreditRequestNotFoundException extends RuntimeException {
    public CreditRequestNotFoundException(String reference) {
        super("Aucune demande avec la référence " + reference);
    }
}
