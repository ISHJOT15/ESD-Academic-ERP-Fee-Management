package edu.iiitb.academicerp.dto;

public record AuthUserResponse(
        String email,
        String name,
        String picture,
        String role,
        String department,
        Long employeeId,
        Long studentId,
        String rollNumber,
        String domainName
) {}
