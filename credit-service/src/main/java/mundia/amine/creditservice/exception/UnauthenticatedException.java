package mundia.amine.creditservice.exception;

public class UnauthenticatedException extends RuntimeException {
    public UnauthenticatedException() {
        super("Connexion requise");
    }
}
