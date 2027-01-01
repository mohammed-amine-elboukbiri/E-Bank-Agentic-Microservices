package mundia.amine.relevesservice.security;

import jakarta.servlet.http.HttpServletRequest;
import mundia.amine.relevesservice.exception.UnauthenticatedException;
import org.springframework.stereotype.Component;

/**
 * PROVISOIRE, en attendant Keycloak : l'identite vient d'en-tetes envoyes par Angular.
 * Meme contrat que credit-service (HeaderCurrentUserProvider) afin de simplifier la migration JWT.
 */
@Component
public class HeaderCurrentUserProvider implements CurrentUserProvider {

    private final HttpServletRequest request;

    public HeaderCurrentUserProvider(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public CurrentUser get() {
        String role = request.getHeader("X-Demo-Role");
        if ("CONSEILLER".equals(role)) return new CurrentUser("conseiller", CurrentUser.Role.CONSEILLER, null);
        if (!"CLIENT".equals(role)) throw new UnauthenticatedException();
        try {
            Long customerId = Long.valueOf(request.getHeader("X-Demo-Customer-Id"));
            return new CurrentUser("client" + customerId, CurrentUser.Role.CLIENT, customerId);
        } catch (NumberFormatException e) {
            throw new UnauthenticatedException();
        }
    }
}
