package org.mekkaoui.imane.creditservice;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.mekkaoui.imane.creditservice.CreditService.Client;

@Service
public class TelegramLinks {
    public record Code(String code, Instant expiresAt) {}
    private final JdbcClient db;
    private final Clock clock;

    public TelegramLinks(JdbcClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    @Transactional
    public Code issue(Client client) {
        var code = new Code(UUID.randomUUID().toString().replace("-", ""), clock.instant().plusSeconds(300));
        db.sql("DELETE FROM telegram_links WHERE subject=? AND telegram_id IS NULL").param(client.subject()).update();
        try {
            db.sql("INSERT INTO telegram_links(subject,client_name,code_hash,expires_at) VALUES (?,?,?,?)")
                    .params(client.subject(), client.clientName(), hash(code.code()), code.expiresAt()).update();
        } catch (DuplicateKeyException linked) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Compte déjà associé");
        }
        return code;
    }

    public void remove(String subject) {
        db.sql("DELETE FROM telegram_links WHERE subject=?").param(subject).update();
    }

    public boolean redeem(long telegramId, String code) {
        if (telegramId <= 0 || code == null || !code.matches("[a-f0-9]{32}")) return false;
        try {
            return db.sql("""
                    UPDATE telegram_links SET telegram_id=?, code_hash=NULL, expires_at=NULL
                    WHERE code_hash=? AND expires_at>? AND telegram_id IS NULL
                    """).params(telegramId, hash(code), clock.instant()).update() == 1;
        } catch (DuplicateKeyException alreadyBound) {
            return false;
        }
    }

    public Optional<Client> verified(long telegramId) {
        return db.sql("SELECT subject,client_name FROM telegram_links WHERE telegram_id=? FOR UPDATE")
                .param(telegramId).query(Client.class).optional();
    }

    private static String hash(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
