package org.mekkaoui.imane.ebankservice;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mekkaoui.imane.ebanksecurity.ServiceToken;
import org.mekkaoui.imane.ebankservice.feign.CustomerRestClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "resilience4j.circuitbreaker.instances.customerService.minimum-number-of-calls=2",
        "resilience4j.circuitbreaker.instances.customerService.sliding-window-size=2",
        "resilience4j.circuitbreaker.instances.customerService.failure-rate-threshold=100",
        "resilience4j.circuitbreaker.instances.customerService.wait-duration-in-open-state=250ms",
        "resilience4j.circuitbreaker.instances.customerService.permitted-number-of-calls-in-half-open-state=1"
})
class CustomerCircuitBreakerTests {
    static HttpServer upstream;
    static final AtomicBoolean offline = new AtomicBoolean();
    static final AtomicInteger calls = new AtomicInteger();
    @MockitoBean ServiceToken token;
    @Autowired CustomerRestClient feign;
    @Autowired CircuitBreakerRegistry registry;

    @DynamicPropertySource
    static void customerEndpoint(DynamicPropertyRegistry props) throws IOException {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/customers/", exchange -> {
            calls.incrementAndGet();
            boolean failed = offline.get();
            byte[] data = (failed ? "{}" : """
                    {"id":1,"name":"Salma","email":"salma@example.test"}
                    """).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(failed ? 503 : 200, data.length);
            try (var body = exchange.getResponseBody()) { body.write(data); }
        });
        upstream.start();
        props.add("spring.cloud.openfeign.client.config.customer-service.url",
                () -> "http://127.0.0.1:" + upstream.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        if (upstream != null) upstream.stop(0);
    }

    @Test
    void skipsHttpWhileOpenAndRecoversAfterTheProbe() throws InterruptedException {
        when(token.authorization()).thenReturn("Bearer test");
        var breaker = registry.circuitBreaker("customerService");
        breaker.reset();
        breaker.getEventPublisher().onStateTransition(event -> System.out.println(event.getStateTransition()));
        assertThat(feign.getCustomerById(1L).getName()).isEqualTo("Salma");
        offline.set(true);
        for (int i = 0; i < 2; i++) assertThat(feign.getCustomerById(1L).getName()).isEqualTo("default");
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        int before = calls.get();
        assertThat(feign.getCustomerById(1L).getName()).isEqualTo("default");
        assertThat(calls.get()).isEqualTo(before);
        assertThat(breaker.getMetrics().getNumberOfNotPermittedCalls()).isEqualTo(1);
        offline.set(false);
        Thread.sleep(350);
        assertThat(feign.getCustomerById(1L).getName()).isEqualTo("Salma");
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }
}
