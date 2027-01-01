package com.university.model;

import com.university.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FeeInvoice {

    private long invoiceId;
    private String invoiceNumber;
    private long studentId;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount = BigDecimal.ZERO;
    private LocalDate dueDate;
    private InvoiceStatus status = InvoiceStatus.PENDING;

    public FeeInvoice() {
    }

    public FeeInvoice(String invoiceNumber, long studentId,
                      BigDecimal totalAmount, LocalDate dueDate) {
        this.invoiceNumber = invoiceNumber;
        this.studentId = studentId;
        this.totalAmount = totalAmount;
        this.dueDate = dueDate;
    }

    public long getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(long invoiceId) {
        this.invoiceId = invoiceId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "FeeInvoice{" +
                "invoiceId=" + invoiceId +
                ", invoiceNumber='" + invoiceNumber + '\'' +
                ", studentId=" + studentId +
                ", totalAmount=" + totalAmount +
                ", paidAmount=" + paidAmount +
                ", dueDate=" + dueDate +
                ", status=" + status +
                '}';
    }
}
