package mundia.amine.relevesservice.exception;

public class StatementNotFoundException extends RuntimeException {
    public StatementNotFoundException(Long id) {
        super("Relevé introuvable : " + id);
    }
}
