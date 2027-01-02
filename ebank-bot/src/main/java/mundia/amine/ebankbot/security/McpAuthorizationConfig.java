package mundia.amine.ebankbot.security;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Ajoute le jeton du compte de service a chaque requete du bot vers les serveurs MCP. */
@Configuration
public class McpAuthorizationConfig {

    @Bean
    McpSyncHttpClientRequestCustomizer mcpBearerToken(KeycloakServiceToken serviceToken) {
        return (request, method, uri, body, context) ->
                request.header("Authorization", "Bearer " + serviceToken.get());
    }
}
