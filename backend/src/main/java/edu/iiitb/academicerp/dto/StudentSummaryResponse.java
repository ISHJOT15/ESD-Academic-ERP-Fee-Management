package edu.iiitb.academicerp.dto;

import java.math.BigDecimal;

public record StudentSummaryResponse(
        Long studentId,
        String rollNumber,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String photographPath,
        BigDecimal cgpa,
        Integer totalCredits,
        Integer graduationYear,
        Long domainId,
        String domainProgram,
        String domainBatch
) {}
