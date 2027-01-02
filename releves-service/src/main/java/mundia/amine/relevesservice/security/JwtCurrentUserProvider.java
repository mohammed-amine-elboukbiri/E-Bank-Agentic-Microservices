package mundia.amine.relevesservice.security;

import mundia.amine.relevesservice.exception.ForbiddenException;
import mundia.amine.relevesservice.exception.UnauthenticatedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Lit l'utilisateur connecte dans le jeton JWT emis par Keycloak (remplace l'identite provisoire par en-tetes).
 * Role CONSEILLER : acces a toutes les donnees. Role CLIENT : le numero client vient de la revendication customerId,
 * ajoutee au jeton par Keycloak a partir de l'attribut du meme nom. Le jeton est signe, il ne peut pas etre falsifie.
 */
@Component
public class JwtCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken token)) throw new UnauthenticatedException();
        Jwt jwt = token.getToken();
        List<String> roles = KeycloakRoleConverter.realmRoles(jwt);
        String username = token.getName();
        if (roles.contains("CONSEILLER")) return new CurrentUser(username, CurrentUser.Role.CONSEILLER, null);
        if (roles.contains("CLIENT")) {
            Long customerId = customerId(jwt);
            if (customerId == null) throw new ForbiddenException("Compte client sans numéro client (attribut customerId dans Keycloak)");
            return new CurrentUser(username, CurrentUser.Role.CLIENT, customerId);
        }
        throw new ForbiddenException("Rôle CLIENT ou CONSEILLER requis");
    }

    private static Long customerId(Jwt jwt) {
        Object value = jwt.getClaims().get("customerId");
        if (value instanceof Number n) return n.longValue();
        if (value == null) return null;
        try {
            return Long.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
