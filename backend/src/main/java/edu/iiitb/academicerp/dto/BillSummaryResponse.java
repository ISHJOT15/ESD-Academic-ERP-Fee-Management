package edu.iiitb.academicerp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BillSummaryResponse(
        Long billId,
        String description,
        BigDecimal amount,
        LocalDate billDate,
        LocalDate deadline,
        long assignedStudentCount,
        BigDecimal totalBilledAmount,
        BigDecimal totalPaidAmount
) {}
