package org.mekkaoui.imane.ebankbot.agents;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

// Test explicite contre deux serveurs démarrés, avec le jeton PKCE du navigateur.
class BankMcpIT {
    private final String jwt = System.getenv("ADVISOR_JWT");
    private final String customersUrl = System.getenv().getOrDefault("CUSTOMER_MCP_URL", "http://localhost:8056");
    private final String bankUrl = System.getenv().getOrDefault("BANK_MCP_URL", "http://localhost:8057");
    private final ObjectMapper json = new ObjectMapper();

    private McpSyncClient open(String url) {
        var transport = HttpClientStreamableHttpTransport.builder(url).endpoint("/mcp")
                .httpRequestCustomizer((request, method, uri, body, context) ->
                        request.setHeader("Authorization", "Bearer " + jwt)).build();
        var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(15)).build();
        client.initialize();
        return client;
    }

    private JsonNode invoke(McpSyncClient client, String name, Map<String, Object> args) {
        var result = client.callTool(new McpSchema.CallToolRequest(name, args));
        assertThat(Boolean.TRUE.equals(result.isError())).as(name).isFalse();
        var text = (McpSchema.TextContent) result.content().getFirst();
        var data = json.readTree(text.text());
        assertThat(data.isEmpty()).as(name).isFalse();
        System.out.println("MCP OK " + name);
        return data;
    }

    @Test
    void listAndCall() {
        try (var customers = open(customersUrl); var bank = open(bankUrl)) {
            assertThat(customers.listTools().tools()).extracting(McpSchema.Tool::name)
                    .contains("getAllCustomers", "findCustomerById", "saveCustomer");
            assertThat(bank.listTools().tools()).extracting(McpSchema.Tool::name)
                    .contains("getAllBankAccounts", "getBankAccountById", "save");
            var people = invoke(customers, "getAllCustomers", Map.of());
            var person = invoke(customers, "findCustomerById", Map.of("id", people.get(0).get("id").asLong()));
            assertThat(person.get("name")).isEqualTo(people.get(0).get("name"));
            var accounts = invoke(bank, "getAllBankAccounts", Map.of());
            var detail = invoke(bank, "getBankAccountById", Map.of("id", accounts.get(0).get("id").asString()));
            assertThat(detail.get("customer").get("name").asString()).isNotEqualTo("default");
            if (Boolean.parseBoolean(System.getenv("MCP_WRITE_TEST"))) {
                var added = invoke(customers, "saveCustomer", Map.of("customer",
                        Map.of("name", "Test MCP", "email", "mcp@example.test")));
                long id = added.get("id").asLong();
                var created = invoke(bank, "save", Map.of("bankAccount",
                        Map.of("type", "CURRENT-ACCOUNT", "balance", 42, "customerId", id)));
                var saved = invoke(bank, "getBankAccountById", Map.of("id", created.get("id").asString()));
                assertThat(saved.get("customer").get("id").asLong()).isEqualTo(id);
                assertThat(saved.get("customer").get("name").asString()).isEqualTo("Test MCP");
            }
        }
    }

    @Test
    void toolSetForModel() {
        var tools = new AdvisorTools(customersUrl, bankUrl);
        var token = new Jwt(jwt, Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "RS256"), Map.of("sub", "test"));
        try (var session = tools.open(new JwtAuthenticationToken(token, List.of(new SimpleGrantedAuthority("ROLE_CLIENT"))))) {
            assertThat(session.callbacks()).isEmpty();
        }
        try (var session = tools.open(new JwtAuthenticationToken(token, List.of(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))) {
            assertThat(session.callbacks()).hasSize(4).allSatisfy(callback ->
                    assertThat(callback.getToolDefinition().name()).doesNotContainIgnoringCase("save"));
        }
    }
}
