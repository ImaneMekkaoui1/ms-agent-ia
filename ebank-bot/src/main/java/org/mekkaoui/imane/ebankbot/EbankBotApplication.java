package org.mekkaoui.imane.ebankbot;

import org.mekkaoui.imane.ebanksecurity.ApiSecurity;
import org.mekkaoui.imane.ebanksecurity.ServiceToken;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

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
