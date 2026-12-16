package org.n3gd0r.crm.gym.infrastructure.actuator;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("gymDataStoreHealthIndicator")
public class CustomHealthIndicator implements HealthIndicator {
    private final JdbcTemplate jdbcTemplate;

    public CustomHealthIndicator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Health health() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (Integer.valueOf(1).equals(result)) {
                return Health.up().withDetail("database", "reachable").build();
            }
            return Health.down().withDetail("database", "unexpected health query result").build();
        } catch (DataAccessException failure) {
            log.warn("Datastore health check failed ({})", failure.getClass().getSimpleName());
            return Health.down().withDetail("database", "unavailable").build();
        }
    }
}
