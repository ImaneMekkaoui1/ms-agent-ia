package org.mekkaoui.imane.creditservice;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TelegramTools {
    static final String UNLINKED = "Associez votre compte avec /lier suivi du code généré dans E-Bank.";
    private final TelegramLinks links;
    private final CreditService credits;

    public TelegramTools(TelegramLinks links, CreditService credits) {
        this.links = links;
        this.credits = credits;
    }

    @McpTool(description = "Associer le compte Telegram avec un code E-Bank à usage unique")
    public String linkTelegram(long telegramId, String code) {
        return links.redeem(telegramId, code) ? "Compte associé. Utilisez /credit ou /demandes."
                : "Association impossible. Vérifiez le code et les associations existantes.";
    }

    @McpTool(description = "Déposer le crédit explicitement confirmé dans le chat privé")
    @Transactional
    public String submitCredit(long telegramId, String amount, int months, String submissionId) {
        var client = links.verified(telegramId);
        if (client.isEmpty()) return UNLINKED;
        var form = new CreditService.Submission(new BigDecimal(amount), months, true);
        Credit credit = credits.create(client.get(), form, Credit.Channel.TELEGRAM, UUID.fromString(submissionId));
        return "Demande enregistrée. Référence " + credit.reference() + " · " + credit.status();
    }

    @McpTool(description = "Lister les statuts des demandes du compte Telegram associé")
    @Transactional
    public String listCredits(long telegramId) {
        var client = links.verified(telegramId);
        if (client.isEmpty()) return UNLINKED;
        var list = credits.personal(client.get().subject());
        if (list.isEmpty()) return "Aucune demande.";
        return list.stream().map(c -> c.reference() + " · " + c.amount() + " MAD · " + c.months()
                + " mois · " + c.status()).collect(Collectors.joining("\n"));
    }
}
