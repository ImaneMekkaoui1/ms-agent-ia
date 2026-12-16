package org.mekkaoui.imane.notificationservice;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:notifications", "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false", "ebank.events.topic=credit-test"})
@AutoConfigureMockMvc
@org.springframework.test.annotation.DirtiesContext
@EmbeddedKafka(partitions = 1, topics = "credit-test", bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class NotificationIntegrationTests {
    @Autowired KafkaListenerEndpointRegistry registry;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired JdbcClient db;
    @Autowired MockMvc http;

    long count() {
        return db.sql("SELECT COUNT(*) FROM notifications").query(Long.class).single();
    }

    @Test
    void consumerCatchesUpAndReplaysExactlyOnceInInbox() throws Exception {
        String decision = """
                {"eventId":"event1","type":"CREDIT_REQUEST_DECIDED","reference":"ref1","subject":"client1",
                "status":"REJECTED","reason":"Dossier incomplet","occurredAt":"2026-02-01T12:00:00Z"}
                """;
        var listener = registry.getListenerContainer("decisions");
        ContainerTestUtils.waitForAssignment(listener, 1);
        listener.stop();
        kafka.send("credit-test", "ref1", decision.replace("DECIDED","CREATED").replace("event1","creation")).get(10, TimeUnit.SECONDS);
        kafka.send("credit-test", "ref1", decision).get(10, TimeUnit.SECONDS);
        assertThat(count()).isZero();
        listener.start();
        await().atMost(Duration.ofSeconds(30)).until(() -> count() == 1);
        kafka.send("credit-test", "ref1", decision).get(10, TimeUnit.SECONDS);
        // Le second client sert de marqueur sur la même partition, après le rejeu.
        kafka.send("credit-test", "ref2", decision.replace("event1","event2").replace("ref1","ref2")
                .replace("client1","client2")).get(10, TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(30)).until(() -> count() == 2);
        http.perform(get("/api/notifications").with(jwt().jwt(j -> j.subject("client1")).authorities(() -> "ROLE_CLIENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reference").value("ref1")).andExpect(jsonPath("$[0].status").value("REJECTED"));
        http.perform(get("/api/notifications").with(jwt().authorities(() -> "ROLE_CONSEILLER"))).andExpect(status().isForbidden());
    }
}
