package org.n3gd0r.crm.gym.application.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.n3gd0r.crm.gym.application.domain.model.AuthenticatedUser;
import org.n3gd0r.crm.gym.application.domain.model.Role;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserAuthenticationUseCase;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserAuthenticationService implements UserAuthenticationUseCase {
    private final ProfileAuthentication authentication;
    private final InputValidation validation;
    private final TraineeRepository trainees;
    private final TrainerRepository trainers;

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUser login(MatchProfile credentials) {
        var user = authentication.participant(credentials);
        log.info("User {} logged in", user.getUsername());
        return new AuthenticatedUser(user.getUsername(), Role.of(user));
    }

    @Override
    @Transactional
    public void changePassword(ChangeUserPasswordCommand command) {
        validation.validate(command);
        var user = authentication.participant(new MatchProfile(command.username(), command.password()));
        user.setPassword(command.newPassword());
        switch (user) {
            case Trainee trainee -> trainees.persist(trainee);
            case Trainer trainer -> trainers.persist(trainer);
            default -> throw new IllegalStateException("Unsupported profile type " + user.getClass());
        }
        log.info("Changed password for user {}", user.getUsername());
    }
}
