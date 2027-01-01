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

            Payment refunded = accounting.refundPayment(first.getPaymentId());
            assertEquals(PaymentStatus.REFUNDED, refunded.getStatus());
            FeeInvoice afterRefund = accounting.findInvoicesByStudentId(studentId).get(0);
            assertEquals(new BigDecimal("60.00"), afterRefund.getPaidAmount());
            assertEquals(InvoiceStatus.PARTIAL, afterRefund.getStatus());
            assertEquals(PaymentStatus.REFUNDED,
                    accounting.findPaymentByTransactionReference(first.getTransactionReference())
                            .orElseThrow().getStatus());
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
                delete(connection, "DELETE FROM payments WHERE invoice_id = ?", invoiceId);
                delete(connection, "DELETE FROM fee_invoices WHERE invoice_id = ?", invoiceId);
            }
            if (studentId > 0) delete(connection, "DELETE FROM students WHERE student_id = ?", studentId);
            if (userId > 0) delete(connection, "DELETE FROM users WHERE user_id = ?", userId);
            if (departmentId > 0) delete(connection, "DELETE FROM departments WHERE department_id = ?", departmentId);
        }
    }

    private void delete(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }
}
