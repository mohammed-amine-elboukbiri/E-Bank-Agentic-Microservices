package mundia.amine.creditservice.exception;

public class AlreadyDecidedException extends RuntimeException {
    public AlreadyDecidedException(String reference) {
        super("La demande " + reference + " a déjà été traitée");
    }
}
