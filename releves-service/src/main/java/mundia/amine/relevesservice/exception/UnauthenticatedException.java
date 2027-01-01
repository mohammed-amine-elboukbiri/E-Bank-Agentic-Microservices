package mundia.amine.relevesservice.exception;

public class UnauthenticatedException extends RuntimeException {
    public UnauthenticatedException() {
        super("Utilisateur non identifié");
    }
}
