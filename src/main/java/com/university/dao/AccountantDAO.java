package com.university.dao;

import com.university.model.FeeInvoice;
import com.university.model.Payment;
import com.university.model.PaymentRefund;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface AccountantDAO {

    FeeInvoice createInvoice(FeeInvoice invoice) throws SQLException;

    List<FeeInvoice> findInvoicesByStudentId(long studentId)
            throws SQLException;

    Payment recordPayment(Payment payment) throws SQLException;

    List<Payment> findPaymentsByInvoiceId(long invoiceId)
            throws SQLException;

    Optional<Payment> findPaymentByTransactionReference(String reference)
            throws SQLException;

    Payment refundPayment(long paymentId) throws SQLException;

    Payment refundPayment(long paymentId, BigDecimal amount, String reason)
            throws SQLException;

    List<PaymentRefund> findRefundsByPaymentId(long paymentId) throws SQLException;
}
