package mundia.amine.ebankbot.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

/**
 * Jeton du compte de service du bot, obtenu aupres de Keycloak par le flux "client credentials".
 * Il porte le role BOT, seul autorise a appeler les outils MCP des microservices.
 * Le jeton est garde en memoire et renouvele 30 secondes avant son expiration.
 */
@Component
public class KeycloakServiceToken {

    private final RestClient restClient = RestClient.create();
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant expiresAt = Instant.EPOCH;

    public KeycloakServiceToken(@Value("${ebank.bot.keycloak.token-uri}") String tokenUri,
                                @Value("${ebank.bot.keycloak.client-id}") String clientId,
                                @Value("${ebank.bot.keycloak.client-secret}") String clientSecret) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String get() {
        if (token == null || Instant.now().isAfter(expiresAt.minusSeconds(30))) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            Map<?, ?> response = restClient.post().uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (response == null || !(response.get("access_token") instanceof String accessToken)) {
                throw new IllegalStateException("Keycloak n'a pas renvoye de jeton pour le client " + clientId);
            }
            long expiresIn = response.get("expires_in") instanceof Number n ? n.longValue() : 60;
            token = accessToken;
            expiresAt = Instant.now().plusSeconds(expiresIn);
        }
        return token;
    }
}
