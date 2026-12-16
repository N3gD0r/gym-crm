package org.n3gd0r.crm.gym.application.domain.service;

import org.n3gd0r.crm.gym.application.domain.exception.ActivationStateException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.TraineeProfile;
import org.n3gd0r.crm.gym.application.mapper.TraineeMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.CreateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.UpdateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserCredentialGenerator;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.n3gd0r.crm.gym.infrastructure.metrics.GymMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.HashSet;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TraineeService implements TraineeUseCase {
    private final TraineeRepository repository;
    private final TrainingRepository trainingRepository;
    private final UserCredentialGenerator credentialGenerator;
    private final ProfileAuthentication authentication;
    private final InputValidation validation;
    private final GymMetrics metrics;
    @Setter(onMethod_ = @Autowired)
    private TraineeMapper mapper;

    @Override
    @Transactional
    public Trainee addTrainee(CreateTraineeCommand command) {
        validation.validate(command);
        String username = credentialGenerator.username(command.firstname(), command.lastname());
        String password = credentialGenerator.password();
        Trainee trainee = mapper.toTrainee(command, username, password);
        repository.persist(trainee);
        metrics.recordTraineeRegistration();
        log.info("Created trainee profile with ID {}", trainee.getUserId());
        return trainee;
    }

    @Override
    @Transactional(readOnly = true)
    public TraineeProfile getTrainee(String username) {
        return profile(authentication.trainee(username));
    }

    @Override
    @Transactional
    public TraineeProfile modifyTrainee(String username, UpdateTraineeCommand command) {
        validation.validate(command);
        Trainee trainee = authentication.trainee(username);
        mapper.updateTrainee(command, trainee);
        repository.persist(trainee);
        log.info("Updated trainee profile with ID {}", trainee.getUserId());
        return profile(trainee);
    }

    @Override
    @Transactional
    public void removeTrainee(String username) {
        Trainee trainee = authentication.trainee(username);
        repository.remove(trainee);
        log.info("Removed trainee profile with ID {} and its trainings", trainee.getUserId());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean matches(MatchProfile credentials) {
        validation.validate(credentials);
        boolean matches = repository.findByUsername(credentials.username())
                .map(profile -> authentication.matches(profile, credentials)).orElse(false);
        if (!matches) {
            log.warn("Trainee credential matching failed");
        }
        return matches;
    }

    @Override
    @Transactional
    public void changeActive(String username, boolean active) {
        var trainee = authentication.trainee(username);
        if (trainee.isActive() == active) {
            throw new ActivationStateException(username, active);
        }
        trainee.setActive(active);
        repository.persist(trainee);
        log.info("Changed active status for trainee ID {} to {}", trainee.getUserId(), active);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(String username, TrainingCriteria criteria) {
        var trainee = authentication.trainee(username);
        return trainingRepository.findByTrainee(trainee.getUsername(), validation.validate(criteria));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(String username) {
        var trainee = authentication.trainee(username);
        return repository.findUnassignedTrainers(trainee.getUserId()).stream()
                .map(authentication::withoutPassword).toList();
    }

    @Override
    @Transactional
    public List<Trainer> updateTrainers(String username, List<String> trainerUsernames) {
        var trainee = authentication.trainee(username);
        if (trainerUsernames == null || trainerUsernames.stream().anyMatch(name -> name == null || name.isBlank())
                || new HashSet<>(trainerUsernames).size() != trainerUsernames.size()) {
            throw new IllegalArgumentException("Trainer usernames must be nonblank and unique");
        }
        var trainers = repository.updateTrainers(trainee.getUserId(), trainerUsernames);
        log.info("Updated trainer assignments for trainee ID {}", trainee.getUserId());
        return trainers.stream().map(authentication::withoutPassword).toList();
    }

    private TraineeProfile profile(Trainee trainee) {
        var trainers = repository.findAssignedTrainers(trainee.getUserId()).stream()
                .map(authentication::withoutPassword).toList();
        return new TraineeProfile(authentication.withoutPassword(trainee), trainers);
    }
}
