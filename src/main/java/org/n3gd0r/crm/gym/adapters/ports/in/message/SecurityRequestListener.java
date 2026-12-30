package org.n3gd0r.crm.gym.adapters.ports.in.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.n3gd0r.crm.gym.adapters.ports.in.message.request.LoginRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.message.response.LoginResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.message.response.PasswordChangeResponse;
import org.n3gd0r.crm.gym.application.domain.exception.AuthenticationException;
import org.n3gd0r.crm.gym.application.domain.exception.TraineeNotFoundException;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.service.ProfileAuthentication;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserAuthenticationUseCase;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityRequestListener {
    private final ProfileAuthentication authentication;
    private final UserAuthenticationUseCase userAuthenticationUseCase;

    @RabbitListener(queues = "${gym.crm.messaging.queues.match}")
    public LoginResponse onUserMatch(LoginRequest loginRequest) {
        if (loginRequest == null || isBlank(loginRequest.username()) || isBlank(loginRequest.password())) {
            return LoginResponse.denied();
        }
        var profile = new MatchProfile(loginRequest.username(), loginRequest.password());
        try {
            var trainee = authentication.trainee(profile);
            return LoginResponse.ok(trainee.getUsername(), "TRAINEE");
        } catch (AuthenticationException | TraineeNotFoundException e) {
            log.debug("Trainee credential check failed for {}", loginRequest.username());
        }
        try {
            var trainer = authentication.trainer(profile);
            return LoginResponse.ok(trainer.getUsername(), "TRAINER");
        } catch (AuthenticationException | TrainerNotFoundException e) {
            log.debug("Trainer credential check failed for {}", loginRequest.username());
        }
        return LoginResponse.denied();
    }

    @RabbitListener(queues = "${gym.crm.messaging.queues.change}")
    public PasswordChangeResponse onPasswordChange(ChangeUserPasswordCommand command) {
        if (command == null || isBlank(command.password()) || isBlank(command.newPassword())) {
            return PasswordChangeResponse.failed("Missing required fields");
        }
        try {
            userAuthenticationUseCase.changePassword(command);
            return PasswordChangeResponse.ok();
        } catch (Exception e) {
            log.warn("Password change for {} rejected: {}", command.username(), e.getMessage());
            return PasswordChangeResponse.failed(e.getMessage() == null ? "Password change failed" : e.getMessage());
        }
    }

    private boolean isBlank(String str) {
        return str == null || str.isBlank();
    }
}
