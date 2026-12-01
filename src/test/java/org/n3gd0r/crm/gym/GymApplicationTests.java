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

        assertThat(trainees.getTrainee(query(trainee)).getPassword()).isNull();
        assertThat(trainers.getTrainer(query(trainer)).getPassword()).isNull();
        var stored = entityManager.createQuery(
                "select u.password from gym_user u where u.username = :name", String.class)
                .setParameter("name", trainee.getUsername()).getSingleResult();
        assertThat(stored).isEqualTo(trainee.getPassword());
        var trainerPassword = entityManager.createQuery(
                "select u.password from gym_user u where u.username = :name", String.class)
                .setParameter("name", trainer.getUsername()).getSingleResult();
        assertThat(trainerPassword).isEqualTo(trainer.getPassword());
    }

    @Test
    void updatesProfilesWithoutChangingUsernamesOrPasswords() {
        var trainee = trainee("Avery", "Hart");
        var trainer = trainer("Morgan", "Cruz");
        trainees.modifyTrainee(credentials(trainee),
                new UpdateTraineeCommand("Alex", "Lane", "New address", BIRTH_DATE.plusDays(1), false));
        trainers.updateTrainer(credentials(trainer),
                new UpdateTrainerCommand("Robin", "Lane", TrainingType.ZUMBA, false));

        var updatedTrainee = trainees.getTrainee(query(trainee));
        assertThat(updatedTrainee.getUsername()).isEqualTo(trainee.getUsername());
        assertThat(updatedTrainee.getFirstname()).isEqualTo("Alex");
        assertThat(updatedTrainee.getLastname()).isEqualTo("Lane");
        assertThat(updatedTrainee.getAddress()).isEqualTo("New address");
        assertThat(updatedTrainee.getDateOfBirth()).isEqualTo(BIRTH_DATE.plusDays(1));
        assertThat(updatedTrainee.isActive()).isFalse();
        var updatedTrainer = trainers.getTrainer(query(trainer));
        assertThat(updatedTrainer.getUsername()).isEqualTo(trainer.getUsername());
        assertThat(updatedTrainer.getFirstname()).isEqualTo("Robin");
        assertThat(updatedTrainer.getLastname()).isEqualTo("Lane");
        assertThat(updatedTrainer.getSpecialization()).isEqualTo(TrainingType.ZUMBA);
        assertThat(updatedTrainer.isActive()).isFalse();
    }

    @Test
    void changesPasswordsOnlyAfterMatchingCurrentCredentials() {
        var trainee = trainee("Password", "Trainee");
        var trainer = trainer("Password", "Trainer");
        assertThatThrownBy(() -> trainees.changePassword(
                new ChangeUserPasswordCommand(trainee.getUsername(), "wrong", "newPassword1")))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainers.changePassword(
                new ChangeUserPasswordCommand(trainer.getUsername(), "wrong", "newPassword2")))
                .isInstanceOf(AuthenticationException.class);

        trainees.changePassword(new ChangeUserPasswordCommand(
                trainee.getUsername(), trainee.getPassword(), "short"));
        String longPassword = "a".repeat(100);
        trainers.changePassword(new ChangeUserPasswordCommand(
                trainer.getUsername(), trainer.getPassword(), longPassword));
        assertThat(trainees.matches(credentials(trainee))).isFalse();
        assertThat(trainers.matches(credentials(trainer))).isFalse();
        assertThat(trainees.matches(new MatchProfile(trainee.getUsername(), "short"))).isTrue();
        assertThat(trainers.matches(new MatchProfile(trainer.getUsername(), longPassword))).isTrue();
        var storedTraineePassword = entityManager.createQuery(
                "select u.password from gym_user u where u.username = :name", String.class)
                .setParameter("name", trainee.getUsername()).getSingleResult();
        assertThat(storedTraineePassword).isEqualTo("short");
        var stored = entityManager.createQuery(
                "select u.password from gym_user u where u.username = :name", String.class)
                .setParameter("name", trainer.getUsername()).getSingleResult();
        assertThat(stored).isEqualTo(longPassword);
    }

    @Test
    void activationIsAToggleAndInactiveProfilesCanReactivate() {
        var trainee = trainee("Toggle", "Trainee");
        var trainer = trainer("Toggle", "Trainer");
        assertThat(trainees.toggleActive(credentials(trainee))).isFalse();
        assertThat(trainers.toggleActive(credentials(trainer))).isFalse();
        assertThat(trainees.getTrainee(query(trainee)).isActive()).isFalse();
        assertThat(trainers.getTrainer(query(trainer)).isActive()).isFalse();
        assertThat(trainees.toggleActive(credentials(trainee))).isTrue();
        assertThat(trainers.toggleActive(credentials(trainer))).isTrue();
        assertThat(trainees.getTrainee(query(trainee)).isActive()).isTrue();
        assertThat(trainers.getTrainer(query(trainer)).isActive()).isTrue();
    }

    @Test
    void deletesOnlyTheTraineeItsUserAssignmentsAndItsTrainings() {
        var trainee = trainee("Casey", "River");
        var other = trainee("Other", "River");
        var trainer = trainer("Coach", "River");
        trainees.updateTrainers(credentials(trainee), List.of(trainer.getUsername()));
        var first = training(trainee, trainer, DATE, TrainingType.YOGA);
        training(trainee, trainer, DATE.plusDays(1), TrainingType.YOGA);
        var unrelated = training(other, trainer, DATE, TrainingType.YOGA);

        trainees.removeTrainee(credentials(trainee));

        assertThat(trainees.matches(credentials(trainee))).isFalse();
        assertThatThrownBy(() -> trainees.getTrainee(query(trainee))).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainings.getTraining(credentials(trainer), new GetTrainingQuery(first.getId())))
                .isInstanceOf(TrainingNotFoundException.class);
        assertThat(trainings.getTraining(credentials(trainer), new GetTrainingQuery(unrelated.getId())))
                .isEqualTo(unrelated);
        assertThat(trainers.getTrainings(credentials(trainer), null, null, null)).containsExactly(unrelated);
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
        training(trainee, trainer, DATE.minusDays(1), TrainingType.YOGA);
        var first = training(trainee, trainer, DATE, TrainingType.YOGA);
        var last = training(trainee, trainer, DATE.plusDays(2), TrainingType.YOGA);
        training(trainee, trainer, DATE.plusDays(3), TrainingType.YOGA);
        training(trainee, trainer, DATE, TrainingType.ZUMBA);
        training(trainee, another, DATE, TrainingType.YOGA);
        training(other, trainer, DATE, TrainingType.YOGA);

        var criteria = new TrainingCriteria(DATE, DATE.plusDays(2), trainer.getUsername(), TrainingType.YOGA);
        assertThat(trainees.getTrainings(credentials(trainee), criteria)).containsExactly(first, last);
        assertThat(trainees.getTrainings(credentials(trainee),
                new TrainingCriteria(DATE, DATE.plusDays(2), "Filter Coach", TrainingType.YOGA)))
                .containsExactly(first, last);
        assertThat(trainees.getTrainings(credentials(trainee),
                new TrainingCriteria(null, null, "Nobody", null))).isEmpty();
        assertThat(trainees.getTrainings(credentials(trainee), ALL)).hasSize(6);
        assertThat(trainees.getTrainings(credentials(trainee),
                new TrainingCriteria(DATE.plusDays(3), null, null, null))).hasSize(1);
        assertThat(trainees.getTrainings(credentials(trainee),
                new TrainingCriteria(null, DATE.minusDays(1), null, null))).hasSize(1);
    }

    @Test
    void trainerFiltersByDatesAndTraineeName() {
        var trainee = trainee("TrainerFilter", "Trainee");
        var other = trainee("TrainerFilter", "Other");
        var trainer = trainer("TrainerFilter", "Coach");
        var first = training(trainee, trainer, DATE, TrainingType.YOGA);
        var last = training(trainee, trainer, DATE.plusDays(1), TrainingType.ZUMBA);
        training(trainee, trainer, DATE.minusDays(1), TrainingType.YOGA);
        training(other, trainer, DATE, TrainingType.YOGA);
        assertThat(trainers.getTrainings(credentials(trainer), DATE, DATE.plusDays(1), trainee.getUsername()))
                .containsExactly(first, last);
        assertThat(trainers.getTrainings(credentials(trainer), DATE, DATE.plusDays(1), "TrainerFilter Trainee"))
                .containsExactly(first, last);
        assertThatThrownBy(() -> trainers.getTrainings(credentials(trainer), DATE.plusDays(1), DATE, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void trainerAssignmentsAreReplacedAndUnknownNamesRollBackTheWholeChange() {
        var trainee = trainee("Assigned", "Trainee");
        var trainer = trainer("Assigned", "Coach");
        var another = trainer("Assigned", "Another");
        var inactive = trainer("Assigned", "Inactive");
        trainers.toggleActive(credentials(inactive));
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
                .extracting(Trainer::getUsername)
                .contains(trainer.getUsername(), another.getUsername(), inactive.getUsername());

        trainees.updateTrainers(credentials(trainee), List.of(inactive.getUsername()));
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
                .extracting(Trainer::getUsername).doesNotContain(inactive.getUsername());
        assertThat(trainees.updateTrainers(credentials(trainee), List.of(trainer.getUsername())))
                .extracting(Trainer::getUsername).containsExactly(trainer.getUsername());
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
                .allSatisfy(profile -> assertThat(profile.getPassword()).isNull())
                .extracting(Trainer::getUsername).doesNotContain(trainer.getUsername());
        assertThatThrownBy(() -> trainees.updateTrainers(credentials(trainee),
                List.of(another.getUsername(), "missing"))).isInstanceOf(TrainerNotFoundException.class);
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
                .extracting(Trainer::getUsername).contains(another.getUsername()).doesNotContain(trainer.getUsername());

        trainees.updateTrainers(credentials(trainee), List.of(another.getUsername()));
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
                .extracting(Trainer::getUsername).contains(trainer.getUsername()).doesNotContain(another.getUsername());
        trainees.updateTrainers(credentials(trainee), List.of());
        assertThat(trainees.getUnassignedTrainers(credentials(trainee)))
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
        assertThatThrownBy(() -> trainees.modifyTrainee(credentials(trainee),
                new UpdateTraineeCommand("", "Name", null, null, true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainers.updateTrainer(credentials(trainer),
                new UpdateTrainerCommand("Name", " ", null, true)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainees.changePassword(
                new ChangeUserPasswordCommand(trainee.getUsername(), trainee.getPassword(), " ")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> trainings.addTraining(credentials(trainee),
                new CreateTrainingCommand(null, trainee.getUserId(), "", null, null, 0)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> new TrainingCriteria(DATE.plusDays(1), DATE, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(credentials(trainee), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(credentials(trainee), List.of("")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(credentials(trainee),
                List.of(trainer.getUsername(), trainer.getUsername()))).isInstanceOf(IllegalArgumentException.class);
        assertThat(trainees.getTrainee(query(trainee)).getFirstname()).isEqualTo("Validate");
    }

    @Test
    void everyProtectedOperationRejectsWrongCredentials() {
        var trainee = trainee("Protected", "Trainee");
        var trainer = trainer("Protected", "Coach");
        var wrongTrainee = new MatchProfile(trainee.getUsername(), "wrong");
        var wrongTrainer = new MatchProfile(trainer.getUsername(), "wrong");
        assertThatThrownBy(() -> trainees.getTrainee(new GetProfileByUserNameQuery(wrongTrainee.username(), "wrong")))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainers.getTrainer(new GetProfileByUserNameQuery(wrongTrainer.username(), "wrong")))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.modifyTrainee(wrongTrainee,
                new UpdateTraineeCommand("Bad", "Name", null, null, false))).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainers.updateTrainer(wrongTrainer,
                new UpdateTrainerCommand("Bad", "Name", TrainingType.YOGA, false)))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.toggleActive(wrongTrainee)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainers.toggleActive(wrongTrainer)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.removeTrainee(wrongTrainee)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.getTrainings(wrongTrainee, ALL)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainers.getTrainings(wrongTrainer, null, null, null))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.getUnassignedTrainers(wrongTrainee)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainees.updateTrainers(wrongTrainee, List.of())).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainings.addTraining(wrongTrainee,
                new CreateTrainingCommand(trainer.getUserId(), trainee.getUserId(), "Name", TrainingType.YOGA, DATE, 30)))
                .isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> trainings.getTraining(wrongTrainer, new GetTrainingQuery(1L)))
                .isInstanceOf(AuthenticationException.class);
        assertThat(trainees.getTrainee(query(trainee)).isActive()).isTrue();
        assertThat(trainers.getTrainer(query(trainer)).getFirstname()).isEqualTo("Protected");
    }

    @Test
    void trainingRequiresExistingParticipantsAndAuthenticatedCaller() {
        var trainee = trainee("Participants", "Trainee");
        var trainer = trainer("Participants", "Coach");
        var stranger = trainee("Participants", "Stranger");
        var otherTrainer = trainer("Participants", "OtherCoach");
        assertThatThrownBy(() -> trainings.addTraining(credentials(trainee),
                new CreateTrainingCommand(Long.MAX_VALUE, trainee.getUserId(), "Name", TrainingType.YOGA, DATE, 30)))
                .isInstanceOf(TrainerNotFoundException.class);
        assertThatThrownBy(() -> trainings.addTraining(credentials(trainer),
                new CreateTrainingCommand(trainer.getUserId(), Long.MAX_VALUE, "Name", TrainingType.YOGA, DATE, 30)))
                .isInstanceOf(TraineeNotFoundException.class);
        var training = trainings.addTraining(credentials(stranger),
                new CreateTrainingCommand(trainer.getUserId(), trainee.getUserId(), "Name", TrainingType.YOGA, DATE, 30));
        assertThat(trainings.getTraining(credentials(trainee), new GetTrainingQuery(training.getId())))
                .isEqualTo(training);
        assertThat(trainings.getTraining(credentials(stranger), new GetTrainingQuery(training.getId())))
                .isEqualTo(training);
        assertThat(trainings.getTraining(credentials(otherTrainer), new GetTrainingQuery(training.getId())))
                .isEqualTo(training);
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
        return trainers.addTrainer(new CreateTrainerCommand(firstName, lastName, TrainingType.YOGA, true));
    }

    private Training training(Trainee trainee, Trainer trainer, LocalDate date, TrainingType type) {
        return trainings.addTraining(credentials(trainee),
                new CreateTrainingCommand(trainer.getUserId(), trainee.getUserId(), "Test training", type, date, 35));
    }

    private static MatchProfile credentials(User user) {
        return new MatchProfile(user.getUsername(), user.getPassword());
    }

    private static GetProfileByUserNameQuery query(User user) {
        return new GetProfileByUserNameQuery(user.getUsername(), user.getPassword());
    }
}
