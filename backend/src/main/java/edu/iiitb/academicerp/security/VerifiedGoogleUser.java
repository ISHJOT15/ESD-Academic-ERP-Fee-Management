package edu.iiitb.academicerp.security;

public record VerifiedGoogleUser(
        String email,
        String name,
        String picture,
        boolean emailVerified
) {}
