CREATE TABLE IF NOT EXISTS payment_refunds (
    refund_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    payment_id BIGINT NOT NULL,
    refund_reference VARCHAR(100) NOT NULL UNIQUE,
    refund_amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    refunded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refund_payment
        FOREIGN KEY (payment_id) REFERENCES payments(payment_id),
    CONSTRAINT chk_refund_amount CHECK (refund_amount > 0)
);
