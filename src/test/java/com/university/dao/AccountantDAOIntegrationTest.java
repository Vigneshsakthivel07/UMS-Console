package com.university.dao;

import com.university.dao.impl.AccountantDAOImpl;
import com.university.dao.impl.AcademicDAOImpl;
import com.university.dao.impl.StudentDAOImpl;
import com.university.enums.InvoiceStatus;
import com.university.enums.PaymentStatus;
import com.university.model.Department;
import com.university.model.FeeInvoice;
import com.university.model.Payment;
import com.university.model.Student;
import com.university.util.DBConnection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountantDAOIntegrationTest {

    @Test
    @EnabledIfSystemProperty(named = "accounting.integration", matches = "true")
    void recordsPaymentsAndRefundsWithoutLosingInvoiceBalance() throws SQLException {
        AccountantDAO accounting = new AccountantDAOImpl();
        StudentDAO students = new StudentDAOImpl();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        long departmentId = 0;
        long studentId = 0;
        long userId = 0;
        long invoiceId = 0;

        try {
            ensureRefundLedgerExists();
            Department department = new AcademicDAOImpl().createDepartment(
                    "Billing Integration " + suffix, "B" + suffix);
            departmentId = department.departmentId();

            Student student = new Student();
            student.setUsername("billing_" + suffix);
            student.setPasswordHash("billing-test-password");
            student.setRegisterNumber("BILL-" + suffix);
            student.setFullName("Billing Test Student");
            student.setEmail("billing_" + suffix + "@example.test");
            student.setPhone("1234567890");
            student.setDepartmentId(departmentId);
            student.setAcademicYear(1);
            students.save(student);
            studentId = student.getStudentId();
            userId = student.getUserId();

            FeeInvoice invoice = accounting.createInvoice(new FeeInvoice(
                    "INV-" + suffix, studentId, new BigDecimal("100.00"),
                    LocalDate.now().plusDays(30)));
            invoiceId = invoice.getInvoiceId();

            Payment first = accounting.recordPayment(new Payment(
                    invoiceId, "TX-" + suffix + "-1",
                    new BigDecimal("40.00"), "CASH"));
            Payment second = accounting.recordPayment(new Payment(
                    invoiceId, "TX-" + suffix + "-2",
                    new BigDecimal("60.00"), "CARD"));
            assertEquals(PaymentStatus.SUCCESS, first.getStatus());
            assertEquals(PaymentStatus.SUCCESS, second.getStatus());
            assertEquals(InvoiceStatus.PAID,
                    accounting.findInvoicesByStudentId(studentId).get(0).getStatus());

            Payment partial = accounting.refundPayment(
                    first.getPaymentId(), new BigDecimal("10.00"), "Partial test refund");
            assertEquals(PaymentStatus.PARTIALLY_REFUNDED, partial.getStatus());
            FeeInvoice afterRefund = accounting.findInvoicesByStudentId(studentId).get(0);
            assertEquals(new BigDecimal("90.00"), afterRefund.getPaidAmount());
            assertEquals(InvoiceStatus.PARTIAL, afterRefund.getStatus());
            assertEquals(PaymentStatus.PARTIALLY_REFUNDED,
                    accounting.findPaymentByTransactionReference(first.getTransactionReference())
                            .orElseThrow().getStatus());
            assertEquals("Partial test refund",
                    accounting.findRefundsByPaymentId(first.getPaymentId()).get(0).reason());
            Payment refunded = accounting.refundPayment(
                    first.getPaymentId(), new BigDecimal("30.00"), "Refund remainder");
            assertEquals(PaymentStatus.REFUNDED, refunded.getStatus());
            assertEquals(2, accounting.findRefundsByPaymentId(first.getPaymentId()).size());
            assertEquals(new BigDecimal("60.00"),
                    accounting.findInvoicesByStudentId(studentId).get(0).getPaidAmount());
            assertThrows(SQLException.class,
                    () -> accounting.refundPayment(first.getPaymentId()));
        } finally {
            cleanup(invoiceId, studentId, userId, departmentId);
        }
    }

    private void cleanup(long invoiceId, long studentId, long userId,
                         long departmentId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (invoiceId > 0) {
                try (PreparedStatement refunds = connection.prepareStatement("""
                        DELETE r FROM payment_refunds r
                        JOIN payments p ON p.payment_id = r.payment_id
                        WHERE p.invoice_id = ?
                        """)) {
                    refunds.setLong(1, invoiceId);
                    refunds.executeUpdate();
                }
                delete(connection, "DELETE FROM payments WHERE invoice_id = ?", invoiceId);
                delete(connection, "DELETE FROM fee_invoices WHERE invoice_id = ?", invoiceId);
            }
            if (studentId > 0) delete(connection, "DELETE FROM students WHERE student_id = ?", studentId);
            if (userId > 0) delete(connection, "DELETE FROM users WHERE user_id = ?", userId);
            if (departmentId > 0) delete(connection, "DELETE FROM departments WHERE department_id = ?", departmentId);
        }
    }

    private void ensureRefundLedgerExists() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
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
                     )
                     """)) {
            statement.executeUpdate();
        }
    }

    private void delete(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }
}
