package org.mekkaoui.imane.ebankbot.telegram;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

// Ce client privé n'est jamais enregistré comme fournisseur d'outils auprès du ChatClient.
@Component
public class CreditMcpClient {
    private final String url;
    private final McpSyncHttpClientRequestCustomizer authorization;

    public CreditMcpClient(@Value("${ebank.credit-url}") String url, McpSyncHttpClientRequestCustomizer authorization) {
        this.url = url;
        this.authorization = authorization;
    }

    public String call(String tool, Map<String, Object> arguments) {
        var transport = HttpClientStreamableHttpTransport.builder(url)
                .endpoint("/mcp").httpRequestCustomizer(authorization).build();
        try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(15)).build()) {
            client.initialize();
            var result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
            if (Boolean.TRUE.equals(result.isError()) || result.content().isEmpty()
                    || !(result.content().getFirst() instanceof McpSchema.TextContent text)) {
                throw new IllegalStateException("Échec de l'appel au service de crédit");
            }
            return text.text();
        }
    }
}
