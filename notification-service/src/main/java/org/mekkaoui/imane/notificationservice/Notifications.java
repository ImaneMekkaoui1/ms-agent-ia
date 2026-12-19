package org.mekkaoui.imane.notificationservice;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

@RestController
public class Notifications {
    record Event(String eventId, String type, String reference, String subject, String status, Instant occurredAt, String reason) {}
    public record Notification(String eventId, String reference, String status, String reason, Instant occurredAt) {}

    private final JdbcClient db;
    private final ObjectMapper json;

    public Notifications(JdbcClient db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    // L'offset n'est validé qu'après la fin de l'INSERT en auto-commit (ou un rejeu reconnu).
    @KafkaListener(id = "decisions", idIsGroup = false, topics = "${ebank.events.topic}")
    public void consume(String payload) {
        Event event = json.readValue(payload, Event.class);
        if (!"CREDIT_REQUEST_DECIDED".equals(event.type())) return;
        try {
            db.sql("""
                    INSERT INTO notifications(event_id, subject, reference, status, reason, occurred_at)
                    VALUES(?,?,?,?,?,?)
                    """).params(event.eventId(), event.subject(), event.reference(), event.status(),
                            event.reason(), event.occurredAt()).update();
        } catch (DuplicateKeyException replay) {
            // L'identifiant d'événement est la seule contrainte unique.
        }
    }

    @GetMapping("/api/notifications")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return db.sql("""
                SELECT event_id, reference, status, reason, occurred_at FROM notifications
                WHERE subject=? ORDER BY occurred_at DESC
                """).param(jwt.getSubject()).query(Notification.class).list();
    }
}
