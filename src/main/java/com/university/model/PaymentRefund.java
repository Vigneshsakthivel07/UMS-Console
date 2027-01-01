package com.university.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentRefund(long refundId, long paymentId,
                            String refundReference, BigDecimal amount,
                            String reason, LocalDateTime refundedAt) {
}
