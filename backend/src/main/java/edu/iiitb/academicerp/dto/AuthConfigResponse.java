package edu.iiitb.academicerp.dto;

public record AuthConfigResponse(
        String googleClientId,
        boolean googleOAuthConfigured
) {}
