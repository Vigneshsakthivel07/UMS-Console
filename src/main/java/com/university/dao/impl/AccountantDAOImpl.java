package com.university.dao.impl;

import com.university.dao.AccountantDAO;
import com.university.enums.InvoiceStatus;
import com.university.enums.PaymentStatus;
import com.university.model.FeeInvoice;
import com.university.model.Payment;
import com.university.model.PaymentRefund;
import com.university.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AccountantDAOImpl implements AccountantDAO {

    @Override
    public FeeInvoice createInvoice(FeeInvoice invoice) throws SQLException {
        validateInvoice(invoice);
        String sql = """
                INSERT INTO fee_invoices
                    (invoice_number, student_id, total_amount, due_date)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, invoice.getInvoiceNumber().trim());
            statement.setLong(2, invoice.getStudentId());
            statement.setBigDecimal(3, invoice.getTotalAmount());
            statement.setDate(4, java.sql.Date.valueOf(invoice.getDueDate()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Invoice was inserted without a generated ID");
                invoice.setInvoiceId(keys.getLong(1));
            }
        }
        return invoice;
    }

    @Override
    public List<FeeInvoice> findInvoicesByStudentId(long studentId) throws SQLException {
        List<FeeInvoice> invoices = new ArrayList<>();
        String sql = """
                SELECT invoice_id, invoice_number, student_id, total_amount,
                       paid_amount, due_date, invoice_status
                FROM fee_invoices
                WHERE student_id = ?
                ORDER BY due_date, invoice_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) invoices.add(mapInvoice(results));
            }
        }
        return invoices;
    }

    @Override
    public Payment recordPayment(Payment payment) throws SQLException {
        validatePayment(payment);
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal total;
                BigDecimal paid;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT total_amount, paid_amount FROM fee_invoices WHERE invoice_id = ? FOR UPDATE")) {
                    statement.setLong(1, payment.getInvoiceId());
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Invoice not found: " + payment.getInvoiceId());
                        total = result.getBigDecimal("total_amount");
                        paid = result.getBigDecimal("paid_amount");
                    }
                }

                BigDecimal newPaid = paid.add(payment.getAmount());
                if (newPaid.compareTo(total) > 0) {
                    throw new SQLException("Payment exceeds the invoice's remaining balance");
                }

                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO payments
                            (invoice_id, transaction_reference, amount, payment_method, payment_status)
                        VALUES (?, ?, ?, ?, 'SUCCESS')
                        """, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, payment.getInvoiceId());
                    statement.setString(2, payment.getTransactionReference().trim());
                    statement.setBigDecimal(3, payment.getAmount());
                    statement.setString(4, payment.getPaymentMethod().trim());
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Payment was inserted without a generated ID");
                        payment.setPaymentId(keys.getLong(1));
                    }
                }

                InvoiceStatus status = newPaid.compareTo(total) == 0
                        ? InvoiceStatus.PAID : InvoiceStatus.PARTIAL;
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE fee_invoices
                        SET paid_amount = ?, invoice_status = ?
                        WHERE invoice_id = ?
                        """)) {
                    statement.setBigDecimal(1, newPaid);
                    statement.setString(2, status.name());
                    statement.setLong(3, payment.getInvoiceId());
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Invoice balance could not be updated");
                    }
                }
                connection.commit();
                payment.setStatus(PaymentStatus.SUCCESS);
                return payment;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<Payment> findPaymentsByInvoiceId(long invoiceId) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        String sql = """
                SELECT p.payment_id, p.invoice_id, p.transaction_reference, p.amount,
                       p.payment_method, p.payment_date, p.payment_status,
                       COALESCE((SELECT SUM(r.refund_amount) FROM payment_refunds r
                                 WHERE r.payment_id = p.payment_id), 0.00) AS refunded_amount
                FROM payments p
                WHERE p.invoice_id = ?
                ORDER BY p.payment_date, p.payment_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, invoiceId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) payments.add(mapPayment(results));
            }
        }
        return payments;
    }

    @Override
    public Optional<Payment> findPaymentByTransactionReference(String reference)
            throws SQLException {
        if (reference == null || reference.isBlank()) {
            throw new SQLException("Transaction reference is required");
        }
        String sql = """
                SELECT p.payment_id, p.invoice_id, p.transaction_reference, p.amount,
                       p.payment_method, p.payment_date, p.payment_status,
                       COALESCE((SELECT SUM(r.refund_amount) FROM payment_refunds r
                                 WHERE r.payment_id = p.payment_id), 0.00) AS refunded_amount
                FROM payments p
                WHERE p.transaction_reference = ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reference.trim());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapPayment(result)) : Optional.empty();
            }
        }
    }

    @Override
    public Payment refundPayment(long paymentId) throws SQLException {
        return refundPayment(paymentId, null, "Full refund");
    }

    @Override
    public Payment refundPayment(long paymentId, BigDecimal amount, String reason)
            throws SQLException {
        if (paymentId <= 0) throw new SQLException("A valid payment ID is required");
        if (amount != null && amount.signum() <= 0) {
            throw new SQLException("Refund amount must be greater than zero");
        }
        if (amount != null) validateCurrencyAmount(amount);
        if (reason == null || reason.isBlank()) throw new SQLException("Refund reason is required");
        if (reason.length() > 255) throw new SQLException("Refund reason cannot exceed 255 characters");

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long invoiceId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT invoice_id FROM payments WHERE payment_id = ?")) {
                    statement.setLong(1, paymentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Payment not found: " + paymentId);
                        invoiceId = result.getLong("invoice_id");
                    }
                }

                BigDecimal invoicePaid;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT paid_amount FROM fee_invoices WHERE invoice_id = ? FOR UPDATE")) {
                    statement.setLong(1, invoiceId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Invoice not found: " + invoiceId);
                        invoicePaid = result.getBigDecimal("paid_amount");
                    }
                }

                Payment payment;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT p.payment_id, p.invoice_id, p.transaction_reference, p.amount,
                               p.payment_method, p.payment_date, p.payment_status,
                               COALESCE((SELECT SUM(r.refund_amount) FROM payment_refunds r
                                         WHERE r.payment_id = p.payment_id), 0.00) AS refunded_amount
                        FROM payments p
                        WHERE p.payment_id = ?
                        FOR UPDATE
                        """)) {
                    statement.setLong(1, paymentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Payment not found: " + paymentId);
                        payment = mapPayment(result);
                    }
                }
                if (payment.getStatus() != PaymentStatus.SUCCESS) {
                    if (payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
                        throw new SQLException("Only successful or partially refunded payments can be refunded");
                    }
                }

                BigDecimal refundable = payment.getAmount().subtract(payment.getRefundedAmount());
                BigDecimal refundAmount = amount == null ? refundable : amount;
                if (refundAmount.signum() <= 0 || refundAmount.compareTo(refundable) > 0) {
                    throw new SQLException("Refund exceeds the payment's remaining refundable amount");
                }
                BigDecimal refundedBalance = invoicePaid.subtract(refundAmount);
                if (refundedBalance.signum() < 0) {
                    throw new SQLException("Invoice balance is inconsistent; refund was not processed");
                }

                BigDecimal newRefundedAmount = payment.getRefundedAmount().add(refundAmount);
                boolean fullyRefunded = newRefundedAmount.compareTo(payment.getAmount()) == 0;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO payment_refunds
                            (payment_id, refund_reference, refund_amount, reason)
                        VALUES (?, ?, ?, ?)
                        """)) {
                    statement.setLong(1, paymentId);
                    statement.setString(2, "REF-" + UUID.randomUUID());
                    statement.setBigDecimal(3, refundAmount);
                    statement.setString(4, reason.trim());
                    statement.executeUpdate();
                }
                if (fullyRefunded) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE payments SET payment_status = 'REFUNDED' WHERE payment_id = ? AND payment_status = 'SUCCESS'")) {
                        statement.setLong(1, paymentId);
                        if (statement.executeUpdate() != 1) {
                            throw new SQLException("Payment status changed; refund was not processed");
                        }
                    }
                }

                InvoiceStatus invoiceStatus = refundedBalance.signum() == 0
                        ? InvoiceStatus.PENDING : InvoiceStatus.PARTIAL;
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE fee_invoices
                        SET paid_amount = ?, invoice_status = ?
                        WHERE invoice_id = ?
                        """)) {
                    statement.setBigDecimal(1, refundedBalance);
                    statement.setString(2, invoiceStatus.name());
                    statement.setLong(3, invoiceId);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Invoice balance could not be updated");
                    }
                }

                connection.commit();
                payment.setRefundedAmount(newRefundedAmount);
                payment.setStatus(fullyRefunded
                        ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
                return payment;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<PaymentRefund> findRefundsByPaymentId(long paymentId) throws SQLException {
            List<PaymentRefund> refunds = new ArrayList<>();
            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT refund_id, payment_id, refund_reference, refund_amount,
                                reason, refunded_at
                         FROM payment_refunds
                         WHERE payment_id = ?
                         ORDER BY refunded_at, refund_id
                         """)) {
                statement.setLong(1, paymentId);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        Timestamp refundedAt = rows.getTimestamp("refunded_at");
                        refunds.add(new PaymentRefund(
                                rows.getLong("refund_id"), rows.getLong("payment_id"),
                                rows.getString("refund_reference"), rows.getBigDecimal("refund_amount"),
                                rows.getString("reason"),
                                refundedAt == null ? null : refundedAt.toLocalDateTime()));
                    }
                }
            }
        return refunds;
    }

    private FeeInvoice mapInvoice(ResultSet result) throws SQLException {
        FeeInvoice invoice = new FeeInvoice();
        invoice.setInvoiceId(result.getLong("invoice_id"));
        invoice.setInvoiceNumber(result.getString("invoice_number"));
        invoice.setStudentId(result.getLong("student_id"));
        invoice.setTotalAmount(result.getBigDecimal("total_amount"));
        invoice.setPaidAmount(result.getBigDecimal("paid_amount"));
        invoice.setDueDate(result.getDate("due_date").toLocalDate());
        invoice.setStatus(InvoiceStatus.valueOf(result.getString("invoice_status")));
        return invoice;
    }

    private Payment mapPayment(ResultSet result) throws SQLException {
        Payment payment = new Payment();
        payment.setPaymentId(result.getLong("payment_id"));
        payment.setInvoiceId(result.getLong("invoice_id"));
        payment.setTransactionReference(result.getString("transaction_reference"));
        payment.setAmount(result.getBigDecimal("amount"));
        payment.setRefundedAmount(result.getBigDecimal("refunded_amount"));
        payment.setPaymentMethod(result.getString("payment_method"));
        Timestamp paidAt = result.getTimestamp("payment_date");
        if (paidAt != null) payment.setPaymentDate(paidAt.toLocalDateTime());
        PaymentStatus status = PaymentStatus.valueOf(result.getString("payment_status"));
        if (status == PaymentStatus.SUCCESS && payment.getRefundedAmount().signum() > 0) {
            status = PaymentStatus.PARTIALLY_REFUNDED;
        }
        payment.setStatus(status);
        return payment;
    }

    private void validateInvoice(FeeInvoice invoice) throws SQLException {
        if (invoice == null) throw new SQLException("Invoice is required");
        if (invoice.getInvoiceNumber() == null || invoice.getInvoiceNumber().isBlank())
            throw new SQLException("Invoice number is required");
        if (invoice.getStudentId() <= 0) throw new SQLException("A valid student ID is required");
        if (invoice.getTotalAmount() == null || invoice.getTotalAmount().signum() <= 0)
            throw new SQLException("Invoice amount must be greater than zero");
        validateCurrencyAmount(invoice.getTotalAmount());
        if (invoice.getDueDate() == null) throw new SQLException("Invoice due date is required");
    }

    private void validatePayment(Payment payment) throws SQLException {
        if (payment == null) throw new SQLException("Payment is required");
        if (payment.getInvoiceId() <= 0) throw new SQLException("A valid invoice ID is required");
        if (payment.getTransactionReference() == null || payment.getTransactionReference().isBlank())
            throw new SQLException("Transaction reference is required");
        if (payment.getAmount() == null || payment.getAmount().signum() <= 0)
            throw new SQLException("Payment amount must be greater than zero");
        validateCurrencyAmount(payment.getAmount());
        if (payment.getPaymentMethod() == null || payment.getPaymentMethod().isBlank())
            throw new SQLException("Payment method is required");
    }

    private void validateCurrencyAmount(BigDecimal amount) throws SQLException {
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new SQLException("Currency amounts support at most two decimal places");
        }
    }
}
