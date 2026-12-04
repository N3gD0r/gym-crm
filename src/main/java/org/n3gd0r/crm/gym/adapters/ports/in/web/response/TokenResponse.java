package org.n3gd0r.crm.gym.adapters.ports.in.web.response;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn) {
}
