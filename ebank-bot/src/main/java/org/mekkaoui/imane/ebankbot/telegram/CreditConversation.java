package org.mekkaoui.imane.ebankbot.telegram;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CreditConversation {
    private record Draft(Instant expires, String amount, Integer months, String submissionId) {}
    private final Map<Long, Draft> drafts = new HashMap<>();
    private final CreditMcpClient mcp;
    private final Clock clock;

    @Autowired
    public CreditConversation(CreditMcpClient mcp) {
        this(mcp, Clock.systemUTC());
    }

    CreditConversation(CreditMcpClient mcp, Clock clock) {
        this.mcp = mcp;
        this.clock = clock;
    }

    // null renvoie uniquement les messages hors parcours au chatbot généraliste.
    public synchronized String handle(long user, String message) {
        String input = message.strip();
        Instant now = clock.instant();
        Draft draft = drafts.get(user);
        drafts.values().removeIf(d -> !d.expires().isAfter(now));
        if (input.startsWith("/lier")) {
            drafts.remove(user);
            if (!input.matches("/lier [a-f0-9]{32}")) return "Utilisez /lier suivi du code E-Bank.";
            return mcp.call("linkTelegram", Map.of("telegramId", user, "code", input.substring(6)));
        }
        if (input.matches("[a-fA-F0-9]{32}")) return "Envoyez le code avec /lier dans ce chat privé.";
        if (input.equalsIgnoreCase("/annuler")) {
            drafts.remove(user);
            return "Brouillon annulé.";
        }
        if (input.equalsIgnoreCase("/demandes")) {
            drafts.remove(user);
            return mcp.call("listCredits", Map.of("telegramId", user));
        }
        if (input.equalsIgnoreCase("/credit")) {
            drafts.put(user, new Draft(now.plusSeconds(600), null, null, UUID.randomUUID().toString()));
            return "Quel montant souhaitez-vous emprunter en MAD ? /annuler pour quitter.";
        }
        if (draft != null && !draft.expires().isAfter(now)) return "Brouillon expiré. Recommencez avec /credit.";
        if (draft == null) {
            if (input.equalsIgnoreCase("CONFIRMER")) return "Aucune demande à confirmer.";
            if (input.equalsIgnoreCase("/start")) return "Bienvenue sur E-Bank. /lier CODE · /credit · /demandes · /annuler";
            return null;
        }
        if (draft.amount() == null) {
            String amount = input.replace(',', '.');
            if (!amount.matches("[0-9]{1,12}(\\.[0-9]{1,2})?") || new BigDecimal(amount).signum() <= 0)
                return "Saisissez un montant positif avec deux décimales au maximum.";
            drafts.put(user, new Draft(draft.expires(), amount, null, draft.submissionId()));
            return "Sur combien de mois (1 à 360) ?";
        }
        if (draft.months() == null) {
            if (!input.matches("[1-9][0-9]{0,2}") || Integer.parseInt(input) > 360)
                return "Saisissez une durée de 1 à 360 mois.";
            drafts.put(user, new Draft(draft.expires(), draft.amount(), Integer.parseInt(input), draft.submissionId()));
            return "Crédit de " + draft.amount() + " MAD sur " + input + " mois. Tapez CONFIRMER ou /annuler.";
        }
        if (!input.equalsIgnoreCase("CONFIRMER")) return "Tapez exactement CONFIRMER ou /annuler.";
        String receipt = mcp.call("submitCredit", Map.of("telegramId", user, "amount", draft.amount(),
                "months", draft.months(), "submissionId", draft.submissionId()));
        drafts.remove(user);
        return receipt;
    }
}
