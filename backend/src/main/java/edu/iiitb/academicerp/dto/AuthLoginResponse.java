package edu.iiitb.academicerp.dto;

public record AuthLoginResponse(
        String token,
        AuthUserResponse user
) {}
