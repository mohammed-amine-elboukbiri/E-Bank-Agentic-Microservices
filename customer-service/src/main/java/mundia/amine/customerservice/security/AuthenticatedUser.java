package mundia.amine.customerservice.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Objects;

/**
 * Utilisateur du jeton en cours. Un client (role CLIENT seul) n'a acces qu'a ses propres donnees :
 * son numero client est la revendication customerId du jeton, ajoutee par Keycloak.
 */
public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

    /** Vrai pour un client ; faux pour un conseiller ou le bot, qui voient toutes les donnees. */
    public static boolean isClientOnly() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        boolean client = false;
        for (GrantedAuthority a : auth.getAuthorities()) {
            if ("ROLE_CONSEILLER".equals(a.getAuthority()) || "ROLE_BOT".equals(a.getAuthority())) return false;
            if ("ROLE_CLIENT".equals(a.getAuthority())) client = true;
        }
        return client;
    }

    public static Long customerId() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt) {
            Object value = jwt.getToken().getClaims().get("customerId");
            if (value instanceof Number n) return n.longValue();
            if (value != null) {
                try {
                    return Long.valueOf(value.toString());
                } catch (NumberFormatException ignored) {
                    // jeton mal configure : traite comme un client sans numero
                }
            }
        }
        return null;
    }

    /** Refuse l'acces (403) si un client demande les donnees d'un autre client. */
    public static void checkCustomer(Long customerId) {
        if (isClientOnly() && (customerId == null || !Objects.equals(customerId, customerId()))) {
            throw new AccessDeniedException("Accès réservé au titulaire");
        }
    }
}
