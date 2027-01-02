package mundia.amine.ebankservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * ebank-service est un "resource server" OAuth2 : chaque requete doit porter un jeton JWT emis par Keycloak
 * (en-tete Authorization: Bearer ...). Le jeton est verifie ici, meme s'il a deja ete verifie par la Gateway.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Outils MCP : reserves au compte de service du bot
                        .requestMatchers("/mcp", "/mcp/**").hasRole("BOT")
                        .requestMatchers(HttpMethod.GET, "/accounts/monthly-operations").hasAnyRole("CONSEILLER", "BOT")
                        .requestMatchers(HttpMethod.POST, "/accounts").hasRole("CONSEILLER")
                        // Le reste de /accounts : client (uniquement ses comptes, verifie dans le controleur) ou conseiller
                        .requestMatchers("/accounts/**").hasAnyRole("CLIENT", "CONSEILLER", "BOT")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakRoleConverter())))
                .build();
    }
}
