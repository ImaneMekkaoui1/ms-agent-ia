package org.mekkaoui.imane.ebanksecurity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@PropertySource("classpath:ebank-security.properties")
public class ApiSecurity {
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rules -> rules
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/mcp", "/mcp/**").hasAuthority("SERVICE_BOT")
                        .requestMatchers(HttpMethod.GET, "/customers/*").hasAnyAuthority("SERVICE_BANK", "ROLE_CONSEILLER")
                        .requestMatchers("/api/advisor/**", "/customers", "/customers/**", "/accounts", "/accounts/**", "/").hasRole("CONSEILLER")
                        .requestMatchers("/api/credits", "/api/credits/**", "/api/telegram/**", "/api/notifications").hasRole("CLIENT")
                        .requestMatchers("/chat", "/chatStream").hasAnyRole("CLIENT", "CONSEILLER")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(ApiSecurity::authentication)))
                .build();
    }

    static JwtAuthenticationToken authentication(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        String client = jwt.getClaimAsString("azp");
        if (jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
            if ("ebank-web".equals(client) && jwt.getClaim("realm_access") instanceof Map<?, ?> realm
                    && realm.get("roles") instanceof List<?> roles) {
                for (String role : List.of("CLIENT", "CONSEILLER")) {
                    if (roles.contains(role)) authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            } else if ("ebank-bot".equals(client)) {
                authorities.add(new SimpleGrantedAuthority("SERVICE_BOT"));
            } else if ("ebank-service".equals(client)) {
                authorities.add(new SimpleGrantedAuthority("SERVICE_BANK"));
            }
        }
        return new JwtAuthenticationToken(jwt, authorities);
    }
}
