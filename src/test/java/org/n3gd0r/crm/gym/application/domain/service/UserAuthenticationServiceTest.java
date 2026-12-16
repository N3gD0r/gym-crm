package org.n3gd0r.crm.gym.application.domain.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.exception.AuthenticationException;
import org.n3gd0r.crm.gym.application.domain.model.Role;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.n3gd0r.crm.gym.application.ports.out.user.LoginAttemptPort;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserAuthenticationServiceTest {
    private final TraineeRepository trainees = mock(TraineeRepository.class);
    private final TrainerRepository trainers = mock(TrainerRepository.class);
    private final LoginAttemptPort loginAttempts = mock(LoginAttemptPort.class);
    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    @Test
    void loginReturnsTheRoleOfTheProfile() {
        var trainer = new Trainer("Jane", "Doe", true, TrainingType.YOGA);
        trainer.setUsername("Jane.Doe");
        trainer.setPassword(passwordEncoder.encode("secret"));
        when(trainers.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainer));
        withService(service -> {
            var user = service.login(new MatchProfile("Jane.Doe", "secret"));
            assertThat(user.username()).isEqualTo("Jane.Doe");
            assertThat(user.role()).isEqualTo(Role.TRAINER);
            assertThatThrownBy(() -> service.login(new MatchProfile("Jane.Doe", "wrong")))
                    .isInstanceOf(AuthenticationException.class);
            verify(loginAttempts).recordFailure(eq("Jane.Doe"), any());
            verify(loginAttempts).reset("Jane.Doe");
        });
    }

    @Test
    void changePasswordChecksTheOldPasswordAndPersistsTheNewOne() {
        var trainee = new Trainee("John", "Smith", null, null, true);
        trainee.setUsername("John.Smith");
        trainee.setPassword(passwordEncoder.encode("old-password"));
        when(trainees.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        withService(service -> {
            assertThatThrownBy(() -> service.changePassword(
                    new ChangeUserPasswordCommand("John.Smith", "wrong", "new-password1")))
                    .isInstanceOf(AuthenticationException.class);
            verify(trainees, never()).persist(any());

            service.changePassword(new ChangeUserPasswordCommand("John.Smith", "old-password", "new-password1"));
            assertThat(trainee.getPassword()).isEqualTo("new-password1");
            verify(trainees).persist(trainee);
            verifyNoInteractions(trainers);

            assertThatThrownBy(() -> service.changePassword(new ChangeUserPasswordCommand("John.Smith", "", "")))
                    .isInstanceOf(ConstraintViolationException.class);
        });
    }

    private void withService(java.util.function.Consumer<UserAuthenticationService> test) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validation = new InputValidation(factory.getValidator());
            var authentication = new ProfileAuthentication(trainees, trainers, validation, passwordEncoder);
            test.accept(new UserAuthenticationService(authentication, validation, trainees, trainers,
                    loginAttempts, java.time.Clock.systemUTC()));
        }
    }
}
