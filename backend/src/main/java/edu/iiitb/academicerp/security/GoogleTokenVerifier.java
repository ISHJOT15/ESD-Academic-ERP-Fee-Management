package edu.iiitb.academicerp.security;

public interface GoogleTokenVerifier {
    VerifiedGoogleUser verify(String idToken);
}
