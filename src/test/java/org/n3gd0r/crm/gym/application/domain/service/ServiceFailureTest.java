package org.n3gd0r.crm.gym.application.domain.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import jakarta.validation.Validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.exception.AuthenticationException;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.mapper.TrainingMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;

class ServiceFailureTest {
    @Test
    void deletingWithoutAuthenticationDoesNotTouchPersistence() {
        var trainees = mock(TraineeRepository.class);
        var trainings = mock(TrainingRepository.class);
        var authentication = mock(ProfileAuthentication.class);
        var credentials = new MatchProfile("missing", "password");
        var service = new TraineeService(trainees, trainings, null, authentication, null);
        when(authentication.trainee(credentials)).thenThrow(new AuthenticationException());

        assertThatThrownBy(() -> service.removeTrainee(credentials)).isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(trainees, trainings);
    }

    @Test
    void creatingTrainingWithAnUnknownTrainerDoesNotMapOrPersistIt() {
        var trainees = mock(TraineeRepository.class);
        var trainers = mock(TrainerRepository.class);
        var trainings = mock(TrainingRepository.class);
        var mapper = mock(TrainingMapper.class);
        var authentication = mock(ProfileAuthentication.class);
        var credentials = new MatchProfile("Test.Trainee", "password");
        var trainee = new Trainee("Test", "Trainee", null, null, true);
        trainee.setUserId(1L);
        when(authentication.participant(credentials)).thenReturn(trainee);
        when(trainers.getEntity(2L)).thenThrow(new TrainerNotFoundException(2L));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var service = new TrainingService(trainings, trainees, trainers, authentication,
                    new InputValidation(factory.getValidator()));
            service.setMapper(mapper);
            var command = new CreateTrainingCommand(2L, 1L, "Test", TrainingType.YOGA, LocalDate.of(2025, 1, 1), 45);

            assertThatThrownBy(() -> service.addTraining(credentials, command)).isInstanceOf(TrainerNotFoundException.class);
            verifyNoInteractions(mapper, trainings);
        }
    }
}
