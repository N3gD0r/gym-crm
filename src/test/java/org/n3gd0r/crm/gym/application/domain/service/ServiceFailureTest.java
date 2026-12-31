package org.n3gd0r.crm.gym.application.domain.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import jakarta.validation.Validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.exception.OperationNotAllowedException;
import org.n3gd0r.crm.gym.application.domain.exception.TraineeNotFoundException;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.mapper.TrainingMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainingtype.TrainingTypeRepository;
import org.n3gd0r.crm.gym.infrastructure.metrics.GymMetrics;

class ServiceFailureTest {
    @Test
    void deletingAnUnknownTraineeDoesNotTouchPersistence() {
        var trainees = mock(TraineeRepository.class);
        var trainings = mock(TrainingRepository.class);
        var authentication = mock(ProfileAuthentication.class);
        var service = new TraineeService(trainees, trainings, null, authentication, null, null);
        when(authentication.trainee("missing")).thenThrow(new TraineeNotFoundException("missing"));

        assertThatThrownBy(() -> service.removeTrainee("missing")).isInstanceOf(TraineeNotFoundException.class);
        verifyNoInteractions(trainees, trainings);
    }

    @Test
    void creatingTrainingWithAnUnknownTrainerDoesNotMapOrPersistIt() {
        var trainings = mock(TrainingRepository.class);
        var trainees = mock(TraineeRepository.class);
        var mapper = mock(TrainingMapper.class);
        var authentication = mock(ProfileAuthentication.class);
        var trainee = new Trainee("Test", "Trainee", null, null, true);
        trainee.setUserId(1L);
        when(authentication.trainee("Test.Trainee")).thenReturn(trainee);
        when(authentication.trainer("Missing.Trainer")).thenThrow(new TrainerNotFoundException("Missing.Trainer"));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var service = new TrainingService(trainings, trainees, mock(TrainingTypeRepository.class), authentication,
                    new InputValidation(factory.getValidator()), mock(GymMetrics.class));
            service.setMapper(mapper);
            var command = new CreateTrainingCommand("Test.Trainee", "Missing.Trainer", "Test",
                    LocalDate.of(2025, 1, 1), 45);

            assertThatThrownBy(() -> service.addTraining("Test.Trainee", command))
                    .isInstanceOf(TrainerNotFoundException.class);
            verifyNoInteractions(mapper, trainings);
        }
    }

    @Test
    void onlyTheParticipantsOfATrainingCanAddIt() {
        var trainings = mock(TrainingRepository.class);
        var trainees = mock(TraineeRepository.class);
        var authentication = mock(ProfileAuthentication.class);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var service = new TrainingService(trainings, trainees, mock(TrainingTypeRepository.class), authentication,
                    new InputValidation(factory.getValidator()), mock(GymMetrics.class));
            var command = new CreateTrainingCommand("Test.Trainee", "Test.Trainer", "Test",
                    LocalDate.of(2025, 1, 1), 45);

            assertThatThrownBy(() -> service.addTraining("Someone.Else", command))
                    .isInstanceOf(OperationNotAllowedException.class);
            verifyNoInteractions(authentication, trainings);
        }
    }
}
