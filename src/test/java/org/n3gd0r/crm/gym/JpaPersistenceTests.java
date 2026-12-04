package org.n3gd0r.crm.gym;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.CreateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.CreateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.training.TrainingUseCase;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class JpaPersistenceTests {
    @Test
    void profilesTrainingsAssignmentsAndConstantTypesSurviveRestart(@TempDir Path directory) {
        String database = "jdbc:h2:file:" + directory.resolve("gym");
        MatchProfile traineeCredentials;
        Long trainingId;
        String trainerUsername;

        try (var context = open(database)) {
            var trainees = context.getBean(TraineeUseCase.class);
            var trainers = context.getBean(TrainerUseCase.class);
            var trainings = context.getBean(TrainingUseCase.class);
            var trainee = trainees.addTrainee(new CreateTraineeCommand("Persistent", "Trainee", null, null, true));
            var trainer = trainers.addTrainer(new CreateTrainerCommand("Persistent", "Trainer", TrainingType.YOGA, true));
            traineeCredentials = new MatchProfile(trainee.getUsername(), trainee.getPassword());
            trainerUsername = trainer.getUsername();
            trainees.updateTrainers(trainee.getUsername(), List.of(trainerUsername));
            trainingId = trainings.addTraining(trainee.getUsername(), new CreateTrainingCommand(trainee.getUsername(),
                    trainerUsername, "Persistent session", LocalDate.of(2025, 1, 1), 45)).getId();
        }

        try (var context = open(database)) {
            var trainees = context.getBean(TraineeUseCase.class);
            assertThat(trainees.matches(traineeCredentials)).isTrue();
            var profile = trainees.getTrainee(traineeCredentials.username());
            assertThat(profile.trainee().getDateOfBirth()).isNull();
            assertThat(profile.trainers()).extracting(trainer -> trainer.getUsername()).containsExactly(trainerUsername);
            assertThat(trainees.getTrainings(traineeCredentials.username(), new TrainingCriteria(null, null, null, null)))
                    .singleElement().satisfies(training -> {
                        assertThat(training.getId()).isEqualTo(trainingId);
                        assertThat(training.getDuration()).isEqualTo(45);
                        assertThat(training.getTrainingType()).isEqualTo(TrainingType.YOGA);
                        assertThat(training.getTrainerUsername()).isEqualTo(trainerUsername);
                    });
            assertThat(trainees.getUnassignedTrainers(traineeCredentials.username()))
                    .extracting(unassigned -> unassigned.getUsername()).doesNotContain(trainerUsername);
            assertThat(context.getBean(TrainerUseCase.class).addTrainer(
                    new CreateTrainerCommand("Persistent", "Trainer", TrainingType.YOGA, true)).getUsername())
                    .isEqualTo("Persistent.Trainer1");
        }
    }

    private ConfigurableApplicationContext open(String database) {
        return new SpringApplicationBuilder(GymApplication.class).run(
                "--spring.datasource.url=" + database, "--spring.jpa.hibernate.ddl-auto=update",
                "--spring.main.banner-mode=off", "--logging.level.root=WARN");
    }
}
