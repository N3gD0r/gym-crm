package org.n3gd0r.crm.gym.infrastructure.actuator;

import java.util.EnumSet;
import java.util.Set;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.out.trainingtype.TrainingTypeRepository;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class TrainingTypeCatalogHealthIndicator implements HealthIndicator {
    private static final Set<TrainingType> EXPECTED_TYPES = Set.copyOf(EnumSet.allOf(TrainingType.class));

    private final TrainingTypeRepository repository;

    public TrainingTypeCatalogHealthIndicator(TrainingTypeRepository repository) {
        this.repository = repository;
    }

    @Override
    public Health health() {
        try {
            var actualTypes = repository.findAll();
            var actualSet = EnumSet.noneOf(TrainingType.class);
            actualSet.addAll(actualTypes);
            boolean complete = actualTypes.size() == EXPECTED_TYPES.size() && actualSet.equals(EXPECTED_TYPES);
            if (complete) {
                return Health.up().withDetail("trainingTypes", actualTypes.size()).build();
            }
            return Health.down()
                    .withDetail("expectedTrainingTypes", EXPECTED_TYPES.size())
                    .withDetail("availableTrainingTypes", actualSet.size())
                    .build();
        } catch (DataAccessException | IllegalArgumentException failure) {
            log.warn("Training type catalog health check failed ({})", failure.getClass().getSimpleName());
            return Health.down().withDetail("trainingTypes", "unavailable").build();
        }
    }
}
