package org.n3gd0r.crm.gym.application.domain.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.application.domain.exception.AuthenticationException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;

class ProfileAuthenticationTest {
    @Test
    void verifiesTheStoredPasswordBeforeReturningTheProfile() {
        var trainees = mock(TraineeRepository.class);
        var trainers = mock(TrainerRepository.class);
        var trainee = new Trainee("First", "Last", null, null, false);
        trainee.setPassword("supplied-password");
        var credentials = new MatchProfile("First.Last", "supplied-password");
        when(trainees.findByUsername(credentials.username())).thenReturn(Optional.of(trainee));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var authentication = new ProfileAuthentication(trainees, trainers,
                    new InputValidation(factory.getValidator()));
            assertThat(authentication.trainee(credentials)).isSameAs(trainee);
            assertThat(authentication.participant(credentials)).isSameAs(trainee);
            assertThat(authentication.withoutPassword(trainee).getPassword()).isNull();
            verifyNoInteractions(trainers);
        }
    }

    @Test
    void missingWrongAndMalformedCredentialsNeverAuthenticate() {
        var trainees = mock(TraineeRepository.class);
        var trainers = mock(TrainerRepository.class);
        var trainee = new Trainee("First", "Last", null, null, true);
        trainee.setPassword("password");
        when(trainees.findByUsername("First.Last")).thenReturn(Optional.of(trainee));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var authentication = new ProfileAuthentication(trainees, trainers,
                    new InputValidation(factory.getValidator()));
            assertThatThrownBy(() -> authentication.trainee(new MatchProfile("First.Last", "wrong")))
                    .isInstanceOf(AuthenticationException.class);
            assertThatThrownBy(() -> authentication.participant(new MatchProfile("missing", "password")))
                    .isInstanceOf(AuthenticationException.class);
            assertThatThrownBy(() -> authentication.trainer(new MatchProfile("missing", "password")))
                    .isInstanceOf(AuthenticationException.class);
            assertThatThrownBy(() -> authentication.trainee(new MatchProfile("", "password")))
                    .isInstanceOf(ConstraintViolationException.class);
            assertThatThrownBy(() -> authentication.participant(null)).isInstanceOf(NullPointerException.class);
            assertThat(authentication.matches(null, new MatchProfile("missing", "password"))).isFalse();
        }
    }
}
