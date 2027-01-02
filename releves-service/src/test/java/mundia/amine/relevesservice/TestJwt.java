package mundia.amine.relevesservice;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** Jetons de test au format Keycloak (realm_access.roles et customerId), sans serveur Keycloak. */
final class TestJwt {

    private TestJwt() {
    }

    static RequestPostProcessor advisor() {
        return jwt().jwt(j -> j.subject("conseiller").claim("preferred_username", "conseiller")
                        .claim("realm_access", Map.of("roles", List.of("CONSEILLER"))))
                .authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));
    }

    static RequestPostProcessor client(Long customerId) {
        return jwt().jwt(j -> {
                    j.subject("client" + customerId).claim("preferred_username", "client" + customerId)
                            .claim("realm_access", Map.of("roles", List.of("CLIENT")));
                    if (customerId != null) j.claim("customerId", customerId);
                })
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }
}
