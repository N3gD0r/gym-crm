package org.n3gd0r.crm.gym.adapters.ports.in.web.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("gym.security.cors")
public class CorsProperties {
    private List<String> allowedOrigins = List.of(
            "http://localhost:3000",
            "http://localhost:4200",
            "http://localhost:5173");

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        var origins = List.copyOf(allowedOrigins);
        if (origins.stream().anyMatch(origin -> origin.contains("*"))) {
            throw new IllegalArgumentException("CORS origins must not contain wildcards");
        }
        this.allowedOrigins = origins;
    }
}
