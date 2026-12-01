package org.n3gd0r.crm.gym.application.domain.service;

import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.mapper.TraineeMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.CreateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.UpdateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.GetProfileByUserNameQuery;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserCredentialGenerator;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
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
        log.info("Created trainee profile with ID {}", trainee.getUserId());
        return trainee;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainee getTrainee(GetProfileByUserNameQuery query) {
        validation.validate(query);
        return authentication.withoutPassword(authentication.trainee(new MatchProfile(query.username(), query.password())));
    }

    @Override
    @Transactional
    public void modifyTrainee(MatchProfile credentials, UpdateTraineeCommand command) {
        Trainee trainee = authentication.trainee(credentials);
        validation.validate(command);
        mapper.updateTrainee(command, trainee);
        repository.persist(trainee);
        log.info("Updated trainee profile with ID {}", trainee.getUserId());
    }

    @Override
    @Transactional
    public void removeTrainee(MatchProfile credentials) {
        Trainee trainee = authentication.trainee(credentials);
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
    public void changePassword(ChangeUserPasswordCommand command) {
        validation.validate(command);
        var trainee = authentication.trainee(new MatchProfile(command.username(), command.password()));
        trainee.setPassword(command.newPassword());
        repository.persist(trainee);
        log.info("Changed password for trainee ID {}", trainee.getUserId());
    }

    @Override
    @Transactional
    public boolean toggleActive(MatchProfile credentials) {
        var trainee = authentication.trainee(credentials);
        trainee.setActive(!trainee.isActive());
        repository.persist(trainee);
        log.info("Changed active status for trainee ID {} to {}", trainee.getUserId(), trainee.isActive());
        return trainee.isActive();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(MatchProfile credentials, TrainingCriteria criteria) {
        var trainee = authentication.trainee(credentials);
        return trainingRepository.findByTrainee(trainee.getUsername(), validation.validate(criteria));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(MatchProfile credentials) {
        var trainee = authentication.trainee(credentials);
        return repository.findUnassignedTrainers(trainee.getUserId()).stream()
                .map(authentication::withoutPassword).toList();
    }

    @Override
    @Transactional
    public List<Trainer> updateTrainers(MatchProfile credentials, List<String> trainerUsernames) {
        var trainee = authentication.trainee(credentials);
        if (trainerUsernames == null || trainerUsernames.stream().anyMatch(name -> name == null || name.isBlank())
                || new HashSet<>(trainerUsernames).size() != trainerUsernames.size()) {
            throw new IllegalArgumentException("Trainer usernames must be nonblank and unique");
        }
        var trainers = repository.updateTrainers(trainee.getUserId(), trainerUsernames);
        log.info("Updated trainer assignments for trainee ID {}", trainee.getUserId());
        return trainers.stream().map(authentication::withoutPassword).toList();
    }
}
