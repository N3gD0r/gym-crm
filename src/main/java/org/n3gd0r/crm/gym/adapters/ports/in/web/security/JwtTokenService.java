package org.n3gd0r.crm.gym.adapters.ports.in.web.security;

import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.application.domain.model.AuthenticatedUser;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * Issues signed access tokens. Validation is done by the resource server through {@link JwtDecoder}.
 */
@Component
@RequiredArgsConstructor
public class JwtTokenService {
    public static final String ROLE_CLAIM = "role";

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    public Jwt issue(AuthenticatedUser user) {
        Instant now = clock.instant();
        var claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.username())
                .issuedAt(now)
                .expiresAt(now.plus(properties.expiration()))
                .claim(ROLE_CLAIM, user.role().name())
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims));
    }
}
