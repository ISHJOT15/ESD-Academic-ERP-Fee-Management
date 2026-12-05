package edu.iiitb.academicerp.security;

public record AuthenticatedUserPrincipal(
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
