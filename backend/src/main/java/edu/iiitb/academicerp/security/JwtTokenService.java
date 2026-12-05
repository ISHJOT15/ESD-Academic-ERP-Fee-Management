package edu.iiitb.academicerp.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtTokenService {

    private final byte[] secretKeyBytes;
    private final long expirationMs;

    public JwtTokenService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:28800000}") long expirationMs
    ) {
        this.secretKeyBytes = deriveKeyBytes(secret);
        this.expirationMs = expirationMs;
    }

    public String generateToken(AuthenticatedUserPrincipal user) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                    .subject(user.email())
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusMillis(expirationMs)))
                    .claim("role", user.role())
                    .claim("name", user.name());

            if (user.picture() != null) builder.claim("picture", user.picture());
            if (user.department() != null) builder.claim("department", user.department());
            if (user.employeeId() != null) builder.claim("employeeId", user.employeeId());
            if (user.studentId() != null) builder.claim("studentId", user.studentId());
            if (user.rollNumber() != null) builder.claim("rollNumber", user.rollNumber());
            if (user.domainName() != null) builder.claim("domainName", user.domainName());

            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), builder.build());
            signedJWT.sign(new MACSigner(secretKeyBytes));
            return signedJWT.serialize();
        } catch (JOSEException ex) {
            throw new IllegalStateException("Failed to sign authentication JWT", ex);
        }
    }

    public Optional<AuthenticatedUserPrincipal> parseAndValidate(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            if (!signedJWT.verify(new MACVerifier(secretKeyBytes))) {
                return Optional.empty();
            }
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date expiresAt = claims.getExpirationTime();
            if (expiresAt == null || expiresAt.before(new Date())) {
                return Optional.empty();
            }
            String email = claims.getSubject();
            String role = claims.getStringClaim("role");
            if (email == null || role == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedUserPrincipal(
                    email,
                    claims.getStringClaim("name"),
                    claims.getStringClaim("picture"),
                    role,
                    claims.getStringClaim("department"),
                    claims.getLongClaim("employeeId"),
                    claims.getLongClaim("studentId"),
                    claims.getStringClaim("rollNumber"),
                    claims.getStringClaim("domainName")
            ));
        } catch (ParseException | JOSEException ex) {
            return Optional.empty();
        }
    }

    private static byte[] deriveKeyBytes(String secret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
