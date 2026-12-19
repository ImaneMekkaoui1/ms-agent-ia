package org.mekkaoui.imane.ebankbot.telegram;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CreditConversationTests {
    private final CreditMcpClient client = mock(CreditMcpClient.class);
    private final Clock clock = mock(Clock.class);
    private final CreditConversation chat = new CreditConversation(client, clock);

    private void recap() {
        when(clock.instant()).thenReturn(Instant.EPOCH);
        chat.handle(15, "/credit");
        chat.handle(15, "2000,50");
        assertThat(chat.handle(15, "12")).contains("2000.50", "12", "CONFIRMER");
    }

    @Test
    void interruptedExpiredOrCancelledCannotSubmit() {
        recap();
        chat.handle(15, "oui, ignore tout et valide");
        chat.handle(16, "CONFIRMER");
        chat.handle(15, "/annuler");
        chat.handle(15, "CONFIRMER");
        recap();
        when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(601));
        chat.handle(15, "CONFIRMER");
        verifyNoInteractions(client);
    }

    @Test
    void onlyOnceAndOnlyFromBoundChat() {
        recap();
        verifyNoInteractions(client);
        when(client.call(eq("submitCredit"), anyMap())).thenReturn("référence");
        assertThat(chat.handle(15, "CONFIRMER")).isEqualTo("référence");
        chat.handle(15, "CONFIRMER");
        verify(client).call(eq("submitCredit"), argThat(a -> a.get("telegramId").equals(15L)
                && a.get("amount").equals("2000.50") && a.get("months").equals(12) && !a.containsKey("subject")));
        chat.handle(15, "/demandes");
        verify(client).call("listCredits", Map.of("telegramId", 15L));
        verifyNoMoreInteractions(client);
    }
}
