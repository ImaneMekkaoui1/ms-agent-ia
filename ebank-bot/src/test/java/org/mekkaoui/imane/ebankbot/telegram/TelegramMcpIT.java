package org.mekkaoui.imane.ebankbot.telegram;

import org.junit.jupiter.api.Test;
import org.mekkaoui.imane.ebanksecurity.ServiceToken;
import static org.assertj.core.api.Assertions.assertThat;

// Exécution explicite contre Keycloak et le serveur MCP locaux, sans contacter Telegram.
class TelegramMcpIT {
    @Test
    void liveConversation() {
        var token = new ServiceToken(System.getenv("KEYCLOAK_ISSUER"), "ebank-bot", System.getenv("BOT_CLIENT_SECRET"));
        var client = new CreditMcpClient(System.getenv("CREDIT_MCP_URL"),
                (request, method, uri, body, context) -> request.setHeader("Authorization", token.authorization()));
        var chat = new CreditConversation(client);
        long sender = Long.parseLong(System.getenv("DEMO_CHAT_ID"));
        String code = System.getenv("DEMO_LINK_CODE");
        if (code != null) {
            assertThat(chat.handle(sender, "/lier " + code)).contains("Compte associé");
            assertThat(chat.handle(sender + 1, "/lier " + code)).contains("impossible");
            chat.handle(sender, "/credit");
            chat.handle(sender, "700");
            chat.handle(sender, "2");
            chat.handle(sender, "/annuler");
            assertThat(chat.handle(sender, "/demandes")).doesNotContain("700.00 MAD");
            chat.handle(sender, "/credit");
            chat.handle(sender, "18500");
            assertThat(chat.handle(sender, "36")).contains("CONFIRMER");
            String receipt = chat.handle(sender, "CONFIRMER");
            assertThat(receipt).contains("Référence");
            assertThat(chat.handle(sender, "/demandes")).contains("18500", "PENDING");
        } else {
            assertThat(chat.handle(sender, "/demandes")).contains(System.getenv("DEMO_REFERENCE"), "ACCEPTED");
        }
        assertThat(chat.handle(sender + 1, "/demandes")).contains("/lier");
    }
}
