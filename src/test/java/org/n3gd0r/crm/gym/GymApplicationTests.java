package org.n3gd0r.crm.gym;

import static org.assertj.core.api.Assertions.*;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.exception.*;
import org.n3gd0r.crm.gym.application.domain.model.*;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.*;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.*;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.training.*;
import org.n3gd0r.crm.gym.application.ports.in.query.user.*;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.training.TrainingUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserAuthenticationUseCase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class GymApplicationTests {
    private static final LocalDate BIRTH_DATE = LocalDate.of(1994, 7, 19);
    private static final LocalDate DATE = LocalDate.of(2025, 6, 17);
    private static final TrainingCriteria ALL = new TrainingCriteria(null, null, null, null);

    @Autowired private TraineeUseCase trainees;
    @Autowired private TrainerUseCase trainers;
    @Autowired private TrainingUseCase trainings;
    @Autowired private UserAuthenticationUseCase users;
    @Autowired private EntityManager entityManager;

    @Test
    void createsProfilesWithGeneratedCredentialsAndSeparateUserRows() {
        var trainee = trainee("Taylor", "Sample");
        var trainer = trainer("Taylor", "Sample");
        assertThat(trainee.getUsername()).isEqualTo("Taylor.Sample");
        assertThat(trainer.getUsername()).isEqualTo("Taylor.Sample1");
        assertThat(trainee.getPassword()).matches("[A-Za-z0-9]{10}");
        assertThat(trainer.getPassword()).matches("[A-Za-z0-9]{10}");
        assertThat(trainees.matches(credentials(trainee))).isTrue();
        assertThat(trainers.matches(credentials(trainer))).isTrue();
        assertThat(trainees.matches(credentials(trainer))).isFalse();
        assertThat(trainers.matches(credentials(trainee))).isFalse();
        assertThat(trainees.matches(new MatchProfile(trainee.getUsername(), "incorrect"))).isFalse();
        assertThat(trainers.matches(new MatchProfile(trainer.getUsername(), "incorrect"))).isFalse();
        assertThat(trainees.matches(new MatchProfile("missing", "incorrect"))).isFalse();
        assertThat(trainers.matches(new MatchProfile("missing", "incorrect"))).isFalse();
        assertThat(users.login(credentials(trainee))).isEqualTo(new AuthenticatedUser(trainee.getUsername(), Role.TRAINEE));
        assertThat(users.login(credentials(trainer))).isEqualTo(new AuthenticatedUser(trainer.getUsername(), Role.TRAINER));
        assertThatThrownBy(() -> users.login(new MatchProfile(trainee.getUsername(), "incorrect")))
                .isInstanceOf(AuthenticationException.class);

        assertThat(trainees.getTrainee(trainee.getUsername()).trainee().getPassword()).isNull();
        assertThat(trainers.getTrainer(trainer.getUsername()).trainer().getPassword()).isNull();
        assertThat(storedPassword(trainee)).isNotEqualTo(trainee.getPassword());
        assertThat(storedPassword(trainer)).isNotEqualTo(trainer.getPassword());
    }

    @Test
    void updatesProfilesWithoutChangingUsernamesPasswordsOrSpecialization() {
        var trainee = trainee("Avery", "Hart");
        var trainer = trainer("Morgan", "Cruz");
        var traineeProfile = trainees.modifyTrainee(trainee.getUsername(),
                new UpdateTraineeCommand("Alex", "Lane", "New address", BIRTH_DATE.plusDays(1), false));
        var trainerProfile = trainers.updateTrainer(trainer.getUsername(),
                new UpdateTrainerCommand("Robin", "Lane", false));
        assertThat(traineeProfile.trainee().getFirstname()).isEqualTo("Alex");
        assertThat(trainerProfile.trainer().getFirstname()).isEqualTo("Robin");

        var updatedTrainee = trainees.getTrainee(trainee.getUsername()).trainee();
        assertThat(updatedTrainee.getUsername()).isEqualTo(trainee.getUsername());
        assertThat(updatedTrainee.getFirstname()).isEqualTo("Alex");
        assertThat(updatedTrainee.getLastname()).isEqualTo("Lane");
        assertThat(updatedTrainee.getAddress()).isEqualTo("New address");
        assertThat(updatedTrainee.getDateOfBirth()).isEqualTo(BIRTH_DATE.plusDays(1));
        assertThat(updatedTrainee.isActive()).isFalse();
        var updatedTrainer = trainers.getTrainer(trainer.getUsername()).trainer();
        assertThat(updatedTrainer.getUsername()).isEqualTo(trainer.getUsername());
        assertThat(updatedTrainer.getFirstname()).isEqualTo("Robin");
        assertThat(updatedTrainer.getLastname()).isEqualTo("Lane");
        assertThat(updatedTrainer.getSpecialization()).isEqualTo(TrainingType.YOGA);
        assertThat(updatedTrainer.isActive()).isFalse();
        assertThat(storedPassword(trainee)).isNotEqualTo(trainee.getPassword());
    }

    @Test
    void profilesListTheirAssignedCounterparts() {
        var trainee = trainee("Listed", "Trainee");
        var trainer = trainer("Listed", "Coach");
        trainees.updateTrainers(trainee.getUsername(), List.of(trainer.getUsername()));
        assertThat(trainees.getTrainee(trainee.getUsername()).trainers())
                .extracting(Trainer::getUsername).containsExactly(trainer.getUsername());
        assertThat(trainers.getTrainer(trainer.getUsername()).trainees())
                .allSatisfy(profile -> assertThat(profile.getPassword()).isNull())
                .extracting(Trainee::getUsername).containsExactly(trainee.getUsername());
    }

    @Test
    void addingTrainingsAssignsTheTrainerToTraineeProfile() {
        var trainee = trainee("Auto", "Assign");
        var trainer = trainer("Auto", "Coach");

        training(trainee, trainer, DATE);
        assertThat(trainees.getTrainee(trainee.getUsername()).trainers())
                .extracting(Trainer::getUsername).containsExactly(trainer.getUsername());
        assertThat(trainers.getTrainer(trainer.getUsername()).trainees())
                .extracting(Trainee::getUsername).containsExactly(trainee.getUsername());
    }

    @Test
    void changesPasswordsOnlyAfterMatchingCurrentCredentials() {
        var trainee = trainee("Password", "Trainee");
        var trainer = trainer("Password", "Trainer");
        assertThatThrownBy(() -> users.changePassword(
                new ChangeUserPasswordCommand(trainee.getUsername(), "wrong", "newPassword1")))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> users.changePassword(
                new ChangeUserPasswordCommand(trainer.getUsername(), "wrong", "newPassword2")))
                .isInstanceOf(AuthenticationException.class);

        users.changePassword(new ChangeUserPasswordCommand(trainee.getUsername(), trainee.getPassword(), "short"));
        String longPassword = "a".repeat(100);
        users.changePassword(new ChangeUserPasswordCommand(trainer.getUsername(), trainer.getPassword(), longPassword));
        assertThat(trainees.matches(credentials(trainee))).isFalse();
        assertThat(trainers.matches(credentials(trainer))).isFalse();
        assertThat(trainees.matches(new MatchProfile(trainee.getUsername(), "short"))).isTrue();
        assertThat(trainers.matches(new MatchProfile(trainer.getUsername(), longPassword))).isTrue();
        assertThat(storedPassword(trainee)).isNotEqualTo("short");
        assertThat(storedPassword(trainer)).isNotEqualTo(longPassword);
    }

    @Test
    void activationIsNotIdempotentAndInactiveProfilesCanReactivate() {
        var trainee = trainee("Toggle", "Trainee");
        var trainer = trainer("Toggle", "Trainer");
        assertThatThrownBy(() -> trainees.changeActive(trainee.getUsername(), true))
                .isInstanceOf(ActivationStateException.class);
        assertThatThrownBy(() -> trainers.changeActive(trainer.getUsername(), true))
                .isInstanceOf(ActivationStateException.class);
        trainees.changeActive(trainee.getUsername(), false);
        trainers.changeActive(trainer.getUsername(), false);
        assertThat(trainees.getTrainee(trainee.getUsername()).trainee().isActive()).isFalse();
        assertThat(trainers.getTrainer(trainer.getUsername()).trainer().isActive()).isFalse();
        assertThatThrownBy(() -> trainees.changeActive(trainee.getUsername(), false))
                .isInstanceOf(ActivationStateException.class);
        trainees.changeActive(trainee.getUsername(), true);
        trainers.changeActive(trainer.getUsername(), true);
        assertThat(trainees.getTrainee(trainee.getUsername()).trainee().isActive()).isTrue();
        assertThat(trainers.getTrainer(trainer.getUsername()).trainer().isActive()).isTrue();
    }

    @Test
    void deletesOnlyTheTraineeItsUserAssignmentsAndItsTrainings() {
        var trainee = trainee("Casey", "River");
        var other = trainee("Other", "River");
        var trainer = trainer("Coach", "River");
        trainees.updateTrainers(trainee.getUsername(), List.of(trainer.getUsername()));
        var first = training(trainee, trainer, DATE);
        training(trainee, trainer, DATE.plusDays(1));
        var unrelated = training(other, trainer, DATE);

        trainees.removeTrainee(trainee.getUsername());

        assertThat(trainees.matches(credentials(trainee))).isFalse();
        assertThatThrownBy(() -> trainees.getTrainee(trainee.getUsername()))
                .isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainings.getTraining(new GetTrainingQuery(first.getId())))
                .isInstanceOf(TrainingNotFoundException.class);
        assertThat(trainings.getTraining(new GetTrainingQuery(unrelated.getId()))).isEqualTo(unrelated);
        assertThat(trainers.getTrainings(trainer.getUsername(), null, null, null)).containsExactly(unrelated);
        assertThat(entityManager.createQuery("select count(u) from gym_user u where u.username = :name", Long.class)
                .setParameter("name", trainee.getUsername()).getSingleResult()).isZero();
        assertThat(entityManager.createNativeQuery(
                "select count(*) from trainee_trainers where trainee_id = :id", Long.class)
                .setParameter("id", trainee.getUserId()).getSingleResult()).isEqualTo(0L);
    }

    @Test
    void traineeFiltersAreInclusiveAndCombineEveryCriterion() {
        var trainee = trainee("Filter", "Trainee");
        var other = trainee("Filter", "Other");
        var trainer = trainer("Filter", "Coach");
        var another = trainer("Filter", "AnotherCoach");
        var zumba = trainer("Filter", "ZumbaCoach", TrainingType.ZUMBA);
        training(trainee, trainer, DATE.minusDays(1));
        var first = training(trainee, trainer, DATE);
        var last = training(trainee, trainer, DATE.plusDays(2));
        training(trainee, trainer, DATE.plusDays(3));
        var zumbaTraining = training(trainee, zumba, DATE);
        training(trainee, another, DATE);
        training(other, trainer, DATE);

        String username = trainee.getUsername();
        var criteria = new TrainingCriteria(DATE, DATE.plusDays(2), trainer.getUsername(), TrainingType.YOGA);
        assertThat(trainees.getTrainings(username, criteria)).containsExactly(first, last);
        assertThat(trainees.getTrainings(username,
                new TrainingCriteria(DATE, DATE.plusDays(2), "Filter Coach", TrainingType.YOGA)))
                .containsExactly(first, last);
        assertThat(trainees.getTrainings(username, new TrainingCriteria(null, null, null, TrainingType.ZUMBA)))
                .containsExactly(zumbaTraining);
        assertThat(trainees.getTrainings(username, new TrainingCriteria(null, null, "Nobody", null))).isEmpty();
        assertThat(trainees.getTrainings(username, ALL)).hasSize(6)
                .allSatisfy(training -> assertThat(training.getTraineeUsername()).isEqualTo(username));
        assertThat(trainees.getTrainings(username, new TrainingCriteria(DATE.plusDays(3), null, null, null)))
                .hasSize(1);
        assertThat(trainees.getTrainings(username, new TrainingCriteria(null, DATE.minusDays(1), null, null)))
                .hasSize(1);
    }

    @Test
    void trainerFiltersByDatesAndTraineeName() {
        var trainee = trainee("TrainerFilter", "Trainee");
        var other = trainee("TrainerFilter", "Other");
        var trainer = trainer("TrainerFilter", "Coach");
        var first = training(trainee, trainer, DATE);
        var last = training(trainee, trainer, DATE.plusDays(1));
        training(trainee, trainer, DATE.minusDays(1));
        training(other, trainer, DATE);
        assertThat(trainers.getTrainings(trainer.getUsername(), DATE, DATE.plusDays(1), trainee.getUsername()))
                .containsExactly(first, last);
        assertThat(trainers.getTrainings(trainer.getUsername(), DATE, DATE.plusDays(1), "TrainerFilter Trainee"))
                .containsExactly(first, last);
        assertThatThrownBy(() -> trainers.getTrainings(trainer.getUsername(), DATE.plusDays(1), DATE, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void trainerAssignmentsAreReplacedAndUnknownNamesRollBackTheWholeChange() {
        var trainee = trainee("Assigned", "Trainee");
        var trainer = trainer("Assigned", "Coach");
        var another = trainer("Assigned", "Another");
        var inactive = trainer("Assigned", "Inactive");
        trainers.changeActive(inactive.getUsername(), false);
        String username = trainee.getUsername();
        assertThat(trainees.getUnassignedTrainers(username))
                .extracting(Trainer::getUsername)
                .contains(trainer.getUsername(), another.getUsername()).doesNotContain(inactive.getUsername());

        assertThat(trainees.updateTrainers(username, List.of(trainer.getUsername())))
                .extracting(Trainer::getUsername).containsExactly(trainer.getUsername());
        assertThat(trainees.getUnassignedTrainers(username))
                .allSatisfy(profile -> assertThat(profile.getPassword()).isNull())
                .extracting(Trainer::getUsername).doesNotContain(trainer.getUsername());
        assertThatThrownBy(() -> trainees.updateTrainers(username, List.of(another.getUsername(), "missing")))
                .isInstanceOf(TrainerNotFoundException.class);
        assertThat(trainees.getUnassignedTrainers(username))
                .extracting(Trainer::getUsername).contains(another.getUsername()).doesNotContain(trainer.getUsername());

        trainees.updateTrainers(username, List.of(another.getUsername()));
        assertThat(trainees.getUnassignedTrainers(username))
                .extracting(Trainer::getUsername).contains(trainer.getUsername()).doesNotContain(another.getUsername());
        trainees.updateTrainers(username, List.of());
        assertThat(trainees.getUnassignedTrainers(username))
                .extracting(Trainer::getUsername).contains(trainer.getUsername(), another.getUsername());
    }

    @Test
    void rejectsInvalidCreateUpdatePasswordTrainingAndAssignmentFields() {
        assertThatThrownBy(() -> trainees.addTrainee(
                new CreateTraineeCommand(" ", "Name", null, null, true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainees.addTrainee(
                new CreateTraineeCommand("Name", "Name", null, LocalDate.now().plusDays(1), true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainers.addTrainer(new CreateTrainerCommand("Name", "Name", null, true)))
                .isInstanceOf(ConstraintViolationException.class);
        var trainee = trainee("Validate", "Trainee");
        var trainer = trainer("Validate", "Coach");
        String username = trainee.getUsername();
        assertThatThrownBy(() -> trainees.modifyTrainee(username,
                new UpdateTraineeCommand("", "Name", null, null, true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainers.updateTrainer(trainer.getUsername(),
                new UpdateTrainerCommand("Name", " ", true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> users.changePassword(
                new ChangeUserPasswordCommand(username, trainee.getPassword(), " ")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainings.addTraining(username,
                new CreateTrainingCommand(username, null, "", null, 0)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> new TrainingCriteria(DATE.plusDays(1), DATE, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(username, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(username, List.of("")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(username,
                List.of(trainer.getUsername(), trainer.getUsername()))).isInstanceOf(IllegalArgumentException.class);
        assertThat(trainees.getTrainee(username).trainee().getFirstname()).isEqualTo("Validate");
    }

    @Test
    void everyOperationRejectsUnknownProfiles() {
        assertThatThrownBy(() -> trainees.getTrainee("missing")).isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainers.getTrainer("missing")).isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainees.modifyTrainee("missing",
                new UpdateTraineeCommand("Bad", "Name", null, null, false)))
                .isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainers.updateTrainer("missing", new UpdateTrainerCommand("Bad", "Name", false)))
                .isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainees.changeActive("missing", false)).isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainers.changeActive("missing", false)).isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainees.removeTrainee("missing")).isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainees.getTrainings("missing", ALL)).isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainers.getTrainings("missing", null, null, null))
                .isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainees.getUnassignedTrainers("missing"))
                .isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainees.updateTrainers("missing", List.of()))
                .isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainings.getTraining(new GetTrainingQuery(Long.MAX_VALUE)))
                .isInstanceOf(TrainingNotFoundException.class);
    }

    @Test
    void trainingRequiresExistingParticipantsAndAParticipatingCaller() {
        var trainee = trainee("Participants", "Trainee");
        var trainer = trainer("Participants", "Coach", TrainingType.STRETCHING);
        var stranger = trainee("Participants", "Stranger");
        assertThatThrownBy(() -> trainings.addTraining(trainee.getUsername(),
                new CreateTrainingCommand(trainee.getUsername(), "missing", "Name", DATE, 30)))
                .isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainings.addTraining(trainer.getUsername(),
                new CreateTrainingCommand("missing", trainer.getUsername(), "Name", DATE, 30)))
                .isInstanceOf(TraineeNotFoundException.class);
        assertThatThrownBy(() -> trainings.addTraining(stranger.getUsername(),
                new CreateTrainingCommand(trainee.getUsername(), trainer.getUsername(), "Name", DATE, 30)))
                .isInstanceOf(OperationNotAllowedException.class);
        var training = trainings.addTraining(trainer.getUsername(),
                new CreateTrainingCommand(trainee.getUsername(), trainer.getUsername(), "Name", DATE, 30));
        assertThat(training.getTrainingType()).isEqualTo(TrainingType.STRETCHING);
        assertThat(trainings.getTraining(new GetTrainingQuery(training.getId()))).isEqualTo(training);
        assertThat(trainings.getTrainingTypes()).contains(TrainingType.YOGA, TrainingType.ZUMBA, TrainingType.STRETCHING);
    }

    @Test
    @Transactional
    void registrationParticipatesInTheCallerTransaction() {
        var trainee = trainee("Rollback", "Profile");
        var trainer = trainer("Rollback", "Profile");
        assertThat(trainee.getUsername()).isEqualTo("Rollback.Profile");
        assertThat(trainer.getUsername()).isEqualTo("Rollback.Profile1");

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThat(trainees.matches(credentials(trainee))).isFalse();
        assertThat(trainers.matches(credentials(trainer))).isFalse();
    }

    private Trainee trainee(String firstName, String lastName) {
        return trainees.addTrainee(new CreateTraineeCommand(firstName, lastName, "Example address", BIRTH_DATE, true));
    }

    private Trainer trainer(String firstName, String lastName) {
        return trainer(firstName, lastName, TrainingType.YOGA);
    }

    private Trainer trainer(String firstName, String lastName, TrainingType specialization) {
        return trainers.addTrainer(new CreateTrainerCommand(firstName, lastName, specialization, true));
    }

    private Training training(Trainee trainee, Trainer trainer, LocalDate date) {
        return trainings.addTraining(trainee.getUsername(), new CreateTrainingCommand(trainee.getUsername(),
                trainer.getUsername(), "Test training", date, 35));
    }

    private String storedPassword(User user) {
        return entityManager.createQuery("select u.password from gym_user u where u.username = :name", String.class)
                .setParameter("name", user.getUsername()).getSingleResult();
    }

    private static MatchProfile credentials(User user) {
        return new MatchProfile(user.getUsername(), user.getPassword());
    }
}
