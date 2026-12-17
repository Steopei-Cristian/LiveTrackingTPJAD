package com.livetracking.auth.token;

import com.livetracking.contracts.api.auth.JwtClaims;
import com.livetracking.contracts.common.Role;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Issues the signed JWT returned at login. The token carries the user id as subject, the role claim
 * ({@link JwtClaims#ROLE}), the issue time and the expiry. Needs the signing key configured by {@link JwtConfig}.
 */
@Service
public class TokenService {

    /** Signs the claims with the RSA private key. */
    private final JwtEncoder encoder;
    /** Supplies the token lifetime. */
    private final JwtProperties properties;
    /** Source of the current time; a fixed clock makes tests deterministic. */
    private final Clock clock;

    /**
     * Creates the service with its collaborators; Spring calls it.
     *
     * @param encoder    signs the claims with the private key
     * @param properties supplies the token lifetime ({@code ttl})
     * @param clock      source of the current time
     */
    public TokenService(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Creates a signed RS256 token for a user, valid from now for the configured lifetime.
     *
     * @param userId the authenticated user's id; becomes the token subject, must not be null
     * @param role   the user's role; written to the role claim, must not be null
     * @return the compact serialised JWT
     * @throws org.springframework.security.oauth2.jwt.JwtEncodingException if signing fails
     */
    public String issue(UUID userId, Role role) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(properties.ttl()))
                .claim(JwtClaims.ROLE, role.name())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
