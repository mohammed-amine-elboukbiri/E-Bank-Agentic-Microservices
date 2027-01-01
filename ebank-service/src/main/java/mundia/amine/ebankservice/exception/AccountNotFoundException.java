package mundia.amine.ebankservice.exception;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String id) {
        super("Aucun compte avec l'identifiant " + id);
    }
}
