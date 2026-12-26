package org.mekkaoui.imane.ebankbot;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.mekkaoui.imane.ebanksecurity.ApiSecurity;
import org.mekkaoui.imane.ebanksecurity.ServiceToken;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(security = @SecurityRequirement(name = "keycloak"))
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication
@Import({ApiSecurity.class, ServiceToken.class})
public class EbankBotApplication {

    @Bean
    McpSyncHttpClientRequestCustomizer mcpAuthorization(ServiceToken token) {
        return (request, method, uri, body, context) -> request.setHeader("Authorization", token.authorization());
    }

    public static void main(String[] args) {
        SpringApplication.run(EbankBotApplication.class, args);
    }

}
