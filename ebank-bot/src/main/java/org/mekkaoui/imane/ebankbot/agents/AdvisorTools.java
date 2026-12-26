package org.mekkaoui.imane.ebankbot.agents;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@Profile("ai")
public record AdvisorTools(@Value("${ebank.customer-url}") String customers,
                           @Value("${ebank.bank-url}") String accounts) {
    private static final Set<String> READ = Set.of("getAllCustomers", "findCustomerById",
            "getAllBankAccounts", "getBankAccountById");

    // Une session par requête. Le modèle ne reçoit ni le JWT ni les outils d'écriture.
    public Session open(JwtAuthenticationToken caller) {
        var session = new Session();
        if (caller.getAuthorities().stream().noneMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()))) {
            return session;
        }
        try {
            for (String url : List.of(customers, accounts)) {
                var transport = HttpClientStreamableHttpTransport.builder(url).endpoint("/mcp")
                        .httpRequestCustomizer((request, method, uri, body, context) ->
                                request.setHeader("Authorization", "Bearer " + caller.getToken().getTokenValue()))
                        .build();
                var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(15)).build();
                session.clients.add(client);
                client.initialize();
            }
            return session;
        } catch (RuntimeException failure) {
            session.close();
            throw failure;
        }
    }

    public static final class Session implements AutoCloseable {
        private final List<McpSyncClient> clients = new ArrayList<>();

        public ToolCallback[] callbacks() {
            if (clients.isEmpty()) return new ToolCallback[0];
            return SyncMcpToolCallbackProvider.builder().mcpClients(clients)
                    .toolFilter((server, tool) -> READ.contains(tool.name())).build().getToolCallbacks();
        }

        public String memoryId(JwtAuthenticationToken caller, String conversationId) {
            return (clients.isEmpty() ? "web-client-" : "web-advisor-") + caller.getName() + "-" + conversationId;
        }

        @Override
        public void close() {
            clients.forEach(McpSyncClient::closeGracefully);
        }
    }
}
