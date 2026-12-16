package org.n3gd0r.crm.gym.infrastructure.actuator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.out.trainingtype.TrainingTypeRepository;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

class CustomHealthIndicatorTest {
    @Test
    void datastoreHealthReportsAvailability() {
        var jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        var health = new CustomHealthIndicator(jdbcTemplate).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("database", "reachable");
    }

    @Test
    void datastoreHealthReportsUnavailableDatabase() {
        var jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));

        var health = new CustomHealthIndicator(jdbcTemplate).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("database", "unavailable");
    }

    @Test
    void trainingTypeCatalogHealthRequiresEveryConfiguredType() {
        var repository = mock(TrainingTypeRepository.class);
        when(repository.findAll()).thenReturn(Arrays.asList(TrainingType.values()));

        var health = new TrainingTypeCatalogHealthIndicator(repository).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("trainingTypes", TrainingType.values().length);
    }

    @Test
    void trainingTypeCatalogHealthReportsMissingTypes() {
        var repository = mock(TrainingTypeRepository.class);
        when(repository.findAll()).thenReturn(List.of(TrainingType.FITNESS));

        var health = new TrainingTypeCatalogHealthIndicator(repository).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("expectedTrainingTypes", TrainingType.values().length);
    }

    @Test
    void trainingTypeCatalogHealthReportsRepositoryFailure() {
        var repository = mock(TrainingTypeRepository.class);
        when(repository.findAll()).thenThrow(new DataAccessResourceFailureException("database unavailable"));

        var health = new TrainingTypeCatalogHealthIndicator(repository).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("trainingTypes", "unavailable");
    }
}
