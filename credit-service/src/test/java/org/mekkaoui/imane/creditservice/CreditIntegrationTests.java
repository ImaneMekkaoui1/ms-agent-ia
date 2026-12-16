package org.mekkaoui.imane.creditservice;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:credits", "ebank.publisher.enabled=false",
        "eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@AutoConfigureMockMvc
class CreditIntegrationTests {
    @Autowired MockMvc http;
    @Autowired TelegramTools telegram;
    @Autowired TelegramLinks links;
    @Autowired CreditService service;
    @Autowired JdbcClient db;
    @Autowired ObjectMapper json;
    @Autowired TransactionTemplate transaction;
    @MockitoBean Clock clock;
    static final Instant START = Instant.parse("2026-01-12T22:00:00Z");
    static final String FORM = """
            {"amount":3500.50,"months":12,"confirmed":true}
            """;
    static final String ACCEPT = """
            {"status":"ACCEPTED","reason":"Financement validé"}
            """;
    static final CreditService.Client SALMA = new CreditService.Client("subject1", "salma");

    RequestPostProcessor client(String id) {
        return jwt().jwt(j -> j.subject(id).claim("preferred_username", "salma")).authorities(() -> "ROLE_CLIENT");
    }

    final RequestPostProcessor advisor = jwt().authorities(() -> "ROLE_CONSEILLER");

    @BeforeEach
    void reset() {
        for (String table : new String[]{"credits", "telegram_links", "credit_outbox"}) {
            db.sql("DELETE FROM " + table).update();
        }
        when(clock.instant()).thenReturn(START);
    }

    @Test
    void bothChannelsOneSubjectAndFinalDecision() throws Exception {
        http.perform(post("/api/credits").with(client("subject1")).contentType(APPLICATION_JSON).content(FORM))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.channel").value("ANGULAR"))
                .andExpect(jsonPath("$.reference").isNotEmpty());
        String response = http.perform(post("/api/telegram/code").with(client("subject1")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String code = json.readTree(response).get("code").asString();
        assertThat(telegram.linkTelegram(15, code)).contains("associé");
        assertThat(links.redeem(16, code)).isFalse();
        String id = UUID.randomUUID().toString();
        String receipt = telegram.submitCredit(15, "9800", 24, id);
        assertThat(telegram.submitCredit(15, "9800", 24, id)).isEqualTo(receipt);
        var credits = service.personal("subject1");
        assertThat(credits).hasSize(2);
        String ref = credits.stream().filter(c -> c.channel() == Credit.Channel.TELEGRAM).findFirst().orElseThrow().reference();
        assertThat(receipt).contains(ref);
        http.perform(get("/api/advisor/credits").with(advisor))
                .andExpect(jsonPath("$.pending").value(2)).andExpect(jsonPath("$.credits.length()").value(2));
        String path = "/api/advisor/credits/" + ref + "/decision";
        http.perform(post(path).with(advisor).contentType(APPLICATION_JSON).content(ACCEPT.replace("Financement validé"," ")))
                .andExpect(status().isBadRequest());
        http.perform(post(path).with(advisor).contentType(APPLICATION_JSON).content(ACCEPT.replace("ACCEPTED","PENDING")))
                .andExpect(status().isBadRequest());
        when(clock.instant()).thenReturn(START.plusSeconds(90));
        http.perform(post(path).with(advisor).contentType(APPLICATION_JSON).content(ACCEPT)).andExpect(status().isOk());
        http.perform(post(path).with(advisor).contentType(APPLICATION_JSON).content(ACCEPT.replace("ACCEPTED","REJECTED")))
                .andExpect(status().isConflict());
        http.perform(get("/api/advisor/credits?from=2026-01-12&to=2026-01-12").with(advisor))
                .andExpect(jsonPath("$.pending").value(1)).andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.rejected").value(0)).andExpect(jsonPath("$.averageSeconds").value(90.0));
        http.perform(get("/api/advisor/credits?from=2026-01-13").with(advisor)).andExpect(jsonPath("$.credits").isEmpty());
        http.perform(get("/api/advisor/credits?from=2026-01-13&to=2026-01-12").with(advisor)).andExpect(status().isBadRequest());
        http.perform(get("/api/credits/" + ref).with(client("subject1"))).andExpect(jsonPath("$.status").value("ACCEPTED"));
        http.perform(get("/api/credits/" + ref).with(client("subject2"))).andExpect(status().isNotFound());
        http.perform(get("/api/credits").with(client("subject2"))).andExpect(jsonPath("$").isEmpty());
        assertThat(telegram.listCredits(15)).contains(ref, "ACCEPTED", "PENDING");
        assertThat(telegram.listCredits(16)).doesNotContain(ref);
        assertThat(db.sql("SELECT DISTINCT event_id FROM credit_outbox").query(String.class).list()).hasSize(3);
        assertThat(db.sql("SELECT payload FROM credit_outbox ORDER BY seq").query(String.class).list())
                .satisfiesExactly(a -> assertThat(a).contains("CREDIT_REQUEST_CREATED"),
                        b -> assertThat(b).contains("CREDIT_REQUEST_CREATED", ref),
                        c -> assertThat(c).contains("CREDIT_REQUEST_DECIDED", ref));
    }

    @Test
    void expiredCodeRevocationAndUnlinkedChat() {
        String old = links.issue(SALMA).code();
        when(clock.instant()).thenReturn(START.plusSeconds(300));
        assertThat(links.redeem(15, old)).isFalse();
        assertThat(links.redeem(15, links.issue(SALMA).code())).isTrue();
        links.remove(SALMA.subject());
        assertThat(telegram.submitCredit(15, "25", 3, UUID.randomUUID().toString())).contains("/lier");
        assertThat(service.personal(SALMA.subject())).isEmpty();
    }

    @Test
    void rejectsSpoofingInvalidAmountsAndWrongRoles() throws Exception {
        http.perform(get("/api/credits")).andExpect(status().isUnauthorized());
        http.perform(get("/api/credits").with(advisor)).andExpect(status().isForbidden());
        http.perform(get("/api/advisor/credits").with(client("subject1"))).andExpect(status().isForbidden());
        http.perform(post("/api/advisor/credits/ref/decision").with(client("subject1"))
                .contentType(APPLICATION_JSON).content(ACCEPT)).andExpect(status().isForbidden());
        http.perform(post("/mcp").with(client("subject1"))).andExpect(status().isForbidden());
        for (String invalid : new String[]{FORM.replace("true","false"), FORM.replace("3500.50","0"),
                FORM.replace("3500.50","9.999"), FORM.replace("12","361"), FORM.replace("12","1.5"),
                FORM.replace("{","{\"subject\":\"other\","), FORM.replace("{","{\"channel\":\"TELEGRAM\",")}) {
            http.perform(post("/api/credits").with(client("subject1")).contentType(APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void rollbackLeavesNoOutboxRecord() {
        transaction.executeWithoutResult(tx -> {
            service.create(SALMA, new CreditService.Submission(java.math.BigDecimal.TEN, 2, true), Credit.Channel.ANGULAR, null);
            tx.setRollbackOnly();
        });
        assertThat(service.personal("subject1")).isEmpty();
        assertThat(db.sql("SELECT COUNT(*) FROM credit_outbox").query(Long.class).single()).isZero();
    }
}
