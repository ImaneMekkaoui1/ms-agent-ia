package org.mekkaoui.imane.creditservice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.UUID;

import static org.mekkaoui.imane.creditservice.Credit.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Validated
public class CreditService {
    public record Client(String subject, String clientName) {}
    public record Submission(@NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
                             @Min(1) @Max(360) int months, @AssertTrue boolean confirmed) {}
    public record Decision(@NotNull Status status, @NotBlank @Size(max = 500) String reason) {}
    public record Dashboard(long pending, long accepted, long rejected, Double averageSeconds, List<Credit> credits) {}
    record Event(String eventId, String type, String reference, String subject, Status status,
                 Instant occurredAt, String reason) {}

    private final JdbcClient db;
    private final Clock clock;
    private final ObjectMapper json;

    public CreditService(JdbcClient db, Clock clock, ObjectMapper json) {
        this.db = db;
        this.clock = clock;
        this.json = json;
    }

    @Transactional
    public Credit create(Client client, @Valid Submission form, Channel channel, UUID submissionId) {
        if (submissionId != null) {
            var existing = db.sql("SELECT * FROM credits WHERE submission_id=? AND subject=?")
                    .params(submissionId.toString(), client.subject()).query(Credit.class).optional();
            if (existing.isPresent()) return existing.get();
        }
        String reference = UUID.randomUUID().toString();
        db.sql("""
                INSERT INTO credits(reference,subject,client_name,amount,months,status,channel,submitted_at,submission_id)
                VALUES (?,?,?,?,?,'PENDING',?,?,?)
                """).params(reference, client.subject(), client.clientName(), form.amount(), form.months(),
                        channel.name(), clock.instant(), submissionId == null ? null : submissionId.toString()).update();
        Credit credit = personal(client.subject(), reference);
        enqueue(credit, "CREDIT_REQUEST_CREATED", credit.submittedAt());
        return credit;
    }

    public Credit personal(String subject, String reference) {
        return db.sql("SELECT * FROM credits WHERE reference=? AND subject=?").params(reference, subject)
                .query(Credit.class).optional().orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public List<Credit> personal(String subject) {
        return db.sql("SELECT * FROM credits WHERE subject=? ORDER BY submitted_at DESC")
                .param(subject).query(Credit.class).list();
    }

    @Transactional
    public Credit decide(String reference, @Valid Decision decision) {
        if (decision.status() == Status.PENDING) throw new ResponseStatusException(BAD_REQUEST);
        int changed = db.sql("""
                UPDATE credits SET status=?, decided_at=?, reason=?
                WHERE reference=? AND status='PENDING'
                """).params(decision.status().name(), clock.instant(), decision.reason().strip(), reference).update();
        Credit credit = db.sql("SELECT * FROM credits WHERE reference=?").param(reference).query(Credit.class)
                .optional().orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (changed == 0) throw new ResponseStatusException(CONFLICT, "Décision définitive");
        enqueue(credit, "CREDIT_REQUEST_DECIDED", credit.decidedAt());
        return credit;
    }

    public Dashboard dashboard(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw new ResponseStatusException(BAD_REQUEST);
        String sql = "SELECT * FROM credits WHERE 1=1";
        if (from != null) sql += " AND submitted_at >= :start";
        if (to != null) sql += " AND submitted_at < :end";
        var query = db.sql(sql + " ORDER BY submitted_at DESC");
        if (from != null) query.param("start", from.atStartOfDay(ZoneOffset.UTC).toInstant());
        if (to != null) query.param("end", to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        var credits = query.query(Credit.class).list();
        long accepted = 0, rejected = 0, elapsed = 0;
        for (Credit credit : credits) {
            if (credit.status() == Status.PENDING) continue;
            if (credit.status() == Status.ACCEPTED) accepted++;
            else rejected++;
            elapsed += Duration.between(credit.submittedAt(), credit.decidedAt()).toMillis();
        }
        long processed = accepted + rejected;
        return new Dashboard(credits.size() - processed, accepted, rejected,
                processed == 0 ? null : elapsed / (1000.0 * processed), credits);
    }

    private void enqueue(Credit credit, String type, Instant time) {
        Event event = new Event(UUID.randomUUID().toString(), type, credit.reference(), credit.subject(),
                credit.status(), time, credit.reason());
        db.sql("INSERT INTO credit_outbox(event_id,reference,payload) VALUES(?,?,?)")
                .params(event.eventId(), event.reference(), json.writeValueAsString(event)).update();
    }
}
