package org.n3gd0r.crm.gym.infrastructure.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.adapters.ports.in.web.security.JwtTokenService;
import org.n3gd0r.crm.gym.application.domain.model.AuthenticatedUser;
import org.n3gd0r.crm.gym.application.domain.model.Role;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.CreateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.CreateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.training.TrainingUseCase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import io.micrometer.core.instrument.MeterRegistry;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:gym-metrics-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class GymMetricsIntegrationTest {
    @Autowired private MeterRegistry meterRegistry;
    @Autowired private TraineeUseCase trainees;
    @Autowired private TrainerUseCase trainers;
    @Autowired private TrainingUseCase trainings;
    @Autowired private JwtTokenService tokenService;
    @Autowired private MockMvc mockMvc;
    @Autowired private PlatformTransactionManager transactionManager;

    @Test
    void recordsCommittedBusinessOperationsAndExposesPrometheusScrape() throws Exception {
        double traineeRegistrations = count("gym.trainee.registrations");
        double trainerRegistrations = count("gym.trainer.registrations");
        double trainingsCreated = count("gym.training.creations");

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        var trainee = trainees.addTrainee(new CreateTraineeCommand("Metric" + suffix, "Trainee", null, null, true));
        var trainer = trainers.addTrainer(new CreateTrainerCommand("Metric" + suffix, "Trainer",
                TrainingType.YOGA, true));
        trainings.addTraining(trainee.getUsername(), new CreateTrainingCommand(trainee.getUsername(),
                trainer.getUsername(), "Metrics test", LocalDate.now(), 30));

        assertThat(count("gym.trainee.registrations")).isEqualTo(traineeRegistrations + 1);
        assertThat(count("gym.trainer.registrations")).isEqualTo(trainerRegistrations + 1);
        assertThat(count("gym.training.creations")).isEqualTo(trainingsCreated + 1);

        String token = tokenService.issue(new AuthenticatedUser("prometheus-scrape", Role.TRAINEE)).getTokenValue();
        mockMvc.perform(get("/actuator/health").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.gymDataStore.status").value("UP"))
                .andExpect(jsonPath("$.components.trainingTypeCatalog.status").value("UP"));
        var response = mockMvc.perform(get("/actuator/prometheus")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(response).contains(
                "gym_trainee_registrations_total",
                "gym_trainer_registrations_total",
                "gym_training_creations_total");

        double registrationsBeforeRollback = count("gym.trainee.registrations");
        new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            trainees.addTrainee(new CreateTraineeCommand("Rollback" + suffix, "Metrics", null, null, true));
            transaction.setRollbackOnly();
        });
        assertThat(count("gym.trainee.registrations")).isEqualTo(registrationsBeforeRollback);
    }

    private double count(String name) {
        return meterRegistry.get(name).counter().count();
    }
}
