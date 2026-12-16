package org.n3gd0r.crm.gym.application.domain.service;

import org.n3gd0r.crm.gym.application.domain.exception.ActivationStateException;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.TrainerProfile;
import org.n3gd0r.crm.gym.application.mapper.TrainerMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.CreateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.UpdateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserCredentialGenerator;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.n3gd0r.crm.gym.infrastructure.metrics.GymMetrics;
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
    private final GymMetrics metrics;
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
        metrics.recordTrainerRegistration();
        log.info("Created trainer profile with ID {}", trainer.getUserId());
        return trainer;
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerProfile getTrainer(String username) {
        return profile(authentication.trainer(username));
    }

    @Override
    @Transactional
    public TrainerProfile updateTrainer(String username, UpdateTrainerCommand command) {
        validation.validate(command);
        Trainer trainer = authentication.trainer(username);
        mapper.updateTrainer(command, trainer);
        repository.persist(trainer);
        log.info("Updated trainer profile with ID {}", trainer.getUserId());
        return profile(trainer);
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
    public void changeActive(String username, boolean active) {
        var trainer = authentication.trainer(username);
        if (trainer.isActive() == active) {
            throw new ActivationStateException(username, active);
        }
        trainer.setActive(active);
        repository.persist(trainer);
        log.info("Changed active status for trainer ID {} to {}", trainer.getUserId(), active);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(String username, LocalDate fromDate, LocalDate toDate, String traineeName) {
        var trainer = authentication.trainer(username);
        var criteria = new TrainingCriteria(fromDate, toDate, traineeName, null);
        return trainingRepository.findByTrainer(trainer.getUsername(), criteria.fromDate(), criteria.toDate(),
                criteria.participantName());
    }

    private TrainerProfile profile(Trainer trainer) {
        var trainees = repository.findAssignedTrainees(trainer.getUserId()).stream()
                .map(authentication::withoutPassword).toList();
        return new TrainerProfile(authentication.withoutPassword(trainer), trainees);
    }
}
