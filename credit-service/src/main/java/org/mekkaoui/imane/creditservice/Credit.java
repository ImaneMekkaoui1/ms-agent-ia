package org.mekkaoui.imane.creditservice;

import java.math.BigDecimal;
import java.time.Instant;

public record Credit(String reference, String subject, String clientName, BigDecimal amount, int months,
                     Status status, Channel channel, Instant submittedAt, Instant decidedAt, String reason) {
    public enum Status { PENDING, ACCEPTED, REJECTED }
    public enum Channel { ANGULAR, TELEGRAM }
}
