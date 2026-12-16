package org.mekkaoui.imane.creditservice;

import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "ebank.publisher.enabled", matchIfMissing = true)
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    record Pending(long seq, String reference, String payload) {}
    private final JdbcClient db;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxPublisher(JdbcClient db, KafkaTemplate<String, String> kafka, @Value("${ebank.events.topic}") String topic) {
        this.db = db;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Bean
    NewTopic creditsTopic() {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    // Une seule boucle par base H2. Chaque lecture voit uniquement les transactions validées.
    @Scheduled(fixedDelayString = "${ebank.publisher.delay:1000}")
    public void publish() {
        var batch = db.sql("SELECT seq, reference, payload FROM credit_outbox ORDER BY seq LIMIT 100")
                .query(Pending.class).list();
        for (Pending message : batch) {
            try {
                kafka.send(topic, message.reference(), message.payload()).get(20, TimeUnit.SECONDS);
                db.sql("DELETE FROM credit_outbox WHERE seq=?").param(message.seq()).update();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception error) {
                log.warn("Publication différée pour le message {} ({})", message.seq(), error.getClass().getSimpleName());
                return;
            }
        }
    }
}
