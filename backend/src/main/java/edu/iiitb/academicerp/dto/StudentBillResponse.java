package edu.iiitb.academicerp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentBillResponse(
        Long studentBillId,
        Long billId,
        Long studentId,
        String rollNumber,
        String studentName,
        String studentEmail,
        Long domainId,
        String domainProgram,
        String domainBatch,
        String description,
        BigDecimal amount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        LocalDate billDate,
        LocalDate deadline,
        String paymentStatus,
        boolean overdue,
        boolean sharedBill,
        long billAssignedCount
) {}
