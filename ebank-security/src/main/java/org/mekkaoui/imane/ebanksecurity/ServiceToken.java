package org.mekkaoui.imane.ebanksecurity;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

public class ServiceToken {
    private final RestClient client;
    private final String clientId;
    private final String secret;
    private Instant renewAt = Instant.MIN;
    private String token;

    public ServiceToken(@Value("${KEYCLOAK_INTERNAL_ISSUER:${spring.security.oauth2.resourceserver.jwt.issuer-uri}}") String issuer,
                        @Value("${spring.application.name}") String clientId,
                        @Value("${ebank.client-secret}") String secret) {
        this.client = RestClient.create(issuer + "/protocol/openid-connect/token");
        this.clientId = clientId;
        this.secret = secret;
    }

    record Response(String access_token, int expires_in) {}

    public synchronized String authorization() {
        if (Instant.now().isAfter(renewAt)) {
            Response response = client.post()
                    .headers(h -> h.setBasicAuth(clientId, secret))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("grant_type=client_credentials")
                    .retrieve().body(Response.class);
            if (response == null || response.access_token() == null) throw new IllegalStateException("Keycloak indisponible");
            token = response.access_token();
            renewAt = Instant.now().plusSeconds(response.expires_in() - 30);
        }
        return "Bearer " + token;
    }
}
