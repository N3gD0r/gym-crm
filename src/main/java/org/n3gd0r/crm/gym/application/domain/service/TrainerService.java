package org.n3gd0r.crm.gym.application.domain.service;

import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.mapper.TrainerMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.CreateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.UpdateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.GetProfileByUserNameQuery;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserCredentialGenerator;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrainerService implements TrainerUseCase {
    private final TrainerRepository repository;
    private final UserCredentialGenerator credentialGenerator;
    private final ProfileAuthentication authentication;
    private final InputValidation validation;
    private final TrainingRepository trainingRepository;
    @Setter(onMethod_ = @Autowired)
    private TrainerMapper mapper;

    @Override
    @Transactional
    public Trainer addTrainer(CreateTrainerCommand command) {
        validation.validate(command);
        String username = credentialGenerator.username(command.firstname(), command.lastname());
        String password = credentialGenerator.password();
        Trainer trainer = mapper.toTrainer(command, username, password);
        repository.persist(trainer);
        log.info("Created trainer profile with ID {}", trainer.getUserId());
        return trainer;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainer getTrainer(GetProfileByUserNameQuery query) {
        validation.validate(query);
        return authentication.withoutPassword(authentication.trainer(new MatchProfile(query.username(), query.password())));
    }

    @Override
    @Transactional
    public void updateTrainer(MatchProfile credentials, UpdateTrainerCommand command) {
        Trainer trainer = authentication.trainer(credentials);
        validation.validate(command);
        mapper.updateTrainer(command, trainer);
        repository.persist(trainer);
        log.info("Updated trainer profile with ID {}", trainer.getUserId());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean matches(MatchProfile credentials) {
        validation.validate(credentials);
        boolean matches = repository.findByUsername(credentials.username())
                .map(profile -> authentication.matches(profile, credentials)).orElse(false);
        if (!matches) {
            log.warn("Trainer credential matching failed");
        }
        return matches;
    }

    @Override
    @Transactional
    public void changePassword(ChangeUserPasswordCommand command) {
        validation.validate(command);
        var trainer = authentication.trainer(new MatchProfile(command.username(), command.password()));
        trainer.setPassword(command.newPassword());
        repository.persist(trainer);
        log.info("Changed password for trainer ID {}", trainer.getUserId());
    }

    @Override
    @Transactional
    public boolean toggleActive(MatchProfile credentials) {
        var trainer = authentication.trainer(credentials);
        trainer.setActive(!trainer.isActive());
        repository.persist(trainer);
        log.info("Changed active status for trainer ID {} to {}", trainer.getUserId(), trainer.isActive());
        return trainer.isActive();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(MatchProfile credentials, LocalDate fromDate, LocalDate toDate,
                                       String traineeName) {
        var trainer = authentication.trainer(credentials);
        var criteria = new TrainingCriteria(fromDate, toDate, traineeName, null);
        return trainingRepository.findByTrainer(trainer.getUsername(), criteria.fromDate(), criteria.toDate(),
                criteria.participantName());
    }
}
