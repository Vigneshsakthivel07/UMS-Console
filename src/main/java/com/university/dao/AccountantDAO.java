package com.university.dao;

import com.university.model.FeeInvoice;
import com.university.model.Payment;

import java.sql.SQLException;
import java.util.List;

public interface AccountantDAO {

    FeeInvoice createInvoice(FeeInvoice invoice) throws SQLException;

    List<FeeInvoice> findInvoicesByStudentId(long studentId)
            throws SQLException;

    Payment recordPayment(Payment payment) throws SQLException;

    List<Payment> findPaymentsByInvoiceId(long invoiceId)
            throws SQLException;
}
