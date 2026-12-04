package org.n3gd0r.crm.gym.adapters.ports.in.web.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param secret     Base64 encoded HMAC-SHA256 key (at least 32 bytes). When blank, a random key is generated at
 *                   startup, so issued tokens become invalid after a restart.
 * @param expiration lifetime of the issued access tokens
 * @param issuer     value of the {@code iss} claim, also checked while validating tokens
 */
@ConfigurationProperties("gym.security.jwt")
public record JwtProperties(
        String secret,
        @DefaultValue("1h") Duration expiration,
        @DefaultValue("gym-crm") String issuer) {
}
