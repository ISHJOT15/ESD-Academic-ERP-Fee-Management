package edu.iiitb.academicerp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DomainFeeAssignmentResponse(
        Long billId,
        Long domainId,
        String domainProgram,
        String domainBatch,
        String description,
        BigDecimal amount,
        LocalDate billDate,
        LocalDate deadline,
        int assignedCount,
        List<StudentBillResponse> studentBills
) {}
