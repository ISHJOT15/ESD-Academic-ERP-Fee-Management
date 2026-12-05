package edu.iiitb.academicerp.security;

import edu.iiitb.academicerp.exception.InvalidOAuthTokenException;
import edu.iiitb.academicerp.exception.OAuthConfigurationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class NimbusGoogleTokenVerifier implements GoogleTokenVerifier {

    private static final String GOOGLE_JWKS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final String googleClientId;
    private volatile NimbusJwtDecoder decoder;

    public NimbusGoogleTokenVerifier(@Value("${app.google.client-id:}") String googleClientId) {
        this.googleClientId = googleClientId == null ? "" : googleClientId.trim();
    }

    @Override
    public VerifiedGoogleUser verify(String idToken) {
        if (googleClientId.isBlank()) {
            throw new OAuthConfigurationException(
                    "Google OAuth Client ID is not configured on the backend. Set GOOGLE_CLIENT_ID and restart."
            );
        }
        if (idToken == null || idToken.isBlank()) {
            throw new InvalidOAuthTokenException("Google ID token must not be blank");
        }

        try {
            Jwt jwt = getOrCreateDecoder().decode(idToken.trim());
            String email = jwt.getClaimAsString("email");
            Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");

            if (email == null || email.isBlank() || !Boolean.TRUE.equals(emailVerified)) {
                throw new InvalidOAuthTokenException("Google account email is missing or not verified");
            }

            String name = jwt.getClaimAsString("name");
            String picture = jwt.getClaimAsString("picture");

            return new VerifiedGoogleUser(
                    email.trim().toLowerCase(),
                    name != null && !name.isBlank() ? name.trim() : email.trim(),
                    picture,
                    true
            );
        } catch (JwtException ex) {
            throw new InvalidOAuthTokenException("Invalid or expired Google ID token: " + ex.getMessage());
        }
    }

    private NimbusJwtDecoder getOrCreateDecoder() {
        if (decoder == null) {
            synchronized (this) {
                if (decoder == null) {
                    NimbusJwtDecoder nimbus = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS_URI).build();
                    OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                            new JwtTimestampValidator(),
                            this::validateIssuerAndAudience
                    );
                    nimbus.setJwtValidator(validator);
                    decoder = nimbus;
                }
            }
        }
        return decoder;
    }

    private OAuth2TokenValidatorResult validateIssuerAndAudience(Jwt jwt) {
        String issuer = jwt.getIssuer() != null ? jwt.getIssuer().toString() : jwt.getClaimAsString("iss");
        if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_issuer", "Untrusted Google token issuer", null)
            );
        }
        List<String> audience = jwt.getAudience();
        if (audience == null || !audience.contains(googleClientId)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_audience", "Google token audience does not match configured Client ID", null)
            );
        }
        return OAuth2TokenValidatorResult.success();
    }
}
