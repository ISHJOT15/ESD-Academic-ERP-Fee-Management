package edu.iiitb.academicerp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateStudentFeeRequest(
        @NotBlank(message = "Fee description is required")
        @Size(max = 255, message = "Description must be at most 255 characters")
        String description,

        @NotNull(message = "Fee amount is required")
        @DecimalMin(value = "0.01", message = "Fee amount must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount must have at most 10 integer digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Bill date is required")
        LocalDate billDate,

        @NotNull(message = "Deadline date is required")
        LocalDate deadline,

        UpdateScope scope
) {
    public enum UpdateScope {
        THIS_STUDENT_ONLY,
        ALL_STUDENTS_ON_BILL
    }
}
