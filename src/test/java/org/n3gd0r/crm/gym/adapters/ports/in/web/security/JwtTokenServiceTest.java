package org.n3gd0r.crm.gym.adapters.ports.in.web.security;

import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.model.AuthenticatedUser;
import org.n3gd0r.crm.gym.application.domain.model.Role;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {
    private static final String SECRET = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final AuthenticatedUser USER = new AuthenticatedUser("John.Smith", Role.TRAINEE);
    private final SecurityConfig config = new SecurityConfig();

    @Test
    void issuedTokensCarryTheUserAndRoleAndAreAcceptedByTheDecoder() {
        var properties = new JwtProperties(SECRET, Duration.ofMinutes(30), "gym-crm");
        var key = config.jwtSigningKey(properties);
        var service = new JwtTokenService(config.jwtEncoder(key), properties, Clock.systemUTC());

        var token = service.issue(USER);
        var decoded = config.jwtDecoder(key, properties).decode(token.getTokenValue());

        assertThat(decoded.getSubject()).isEqualTo("John.Smith");
        assertThat(decoded.getClaimAsString(JwtTokenService.ROLE_CLAIM)).isEqualTo("TRAINEE");
        assertThat(Duration.between(decoded.getIssuedAt(), decoded.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
        var authentication = config.jwtAuthenticationConverter().convert(decoded);
        assertThat(authentication.getName()).isEqualTo("John.Smith");
        assertThat(authentication.getAuthorities()).extracting(authority -> authority.getAuthority()).contains("ROLE_TRAINEE")
                .doesNotContain("ROLE_TRAINER");
    }

    @Test
    void expiredForeignIssuerAndForeignKeyTokensAreRejected() {
        var properties = new JwtProperties(SECRET, Duration.ofMinutes(5), "gym-crm");
        var key = config.jwtSigningKey(properties);
        var decoder = config.jwtDecoder(key, properties);
        var past = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);

        var expired = new JwtTokenService(config.jwtEncoder(key), properties, past).issue(USER);
        assertThatThrownBy(() -> decoder.decode(expired.getTokenValue())).isInstanceOf(JwtValidationException.class);

        var otherIssuer = new JwtProperties(SECRET, Duration.ofMinutes(5), "someone-else");
        var foreign = new JwtTokenService(config.jwtEncoder(key), otherIssuer, Clock.systemUTC()).issue(USER);
        assertThatThrownBy(() -> decoder.decode(foreign.getTokenValue())).isInstanceOf(JwtValidationException.class);

        var randomKey = config.jwtSigningKey(new JwtProperties(" ", Duration.ofMinutes(5), "gym-crm"));
        var forged = new JwtTokenService(config.jwtEncoder(randomKey), properties, Clock.systemUTC()).issue(USER);
        assertThatThrownBy(() -> decoder.decode(forged.getTokenValue())).isInstanceOf(BadJwtException.class);
    }

    @Test
    void shortSecretsAreRefused() {
        var properties = new JwtProperties(Base64.getEncoder().encodeToString("short".getBytes()),
                Duration.ofMinutes(5), "gym-crm");
        assertThatThrownBy(() -> config.jwtSigningKey(properties)).isInstanceOf(IllegalStateException.class);
    }
}
