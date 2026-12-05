package edu.iiitb.academicerp.dto;

public record DomainResponse(
        Long domainId,
        String program,
        String batch,
        Integer capacity,
        String qualification,
        long studentCount
) {}
