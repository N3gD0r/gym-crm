package org.n3gd0r.crm.gym.application.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.n3gd0r.crm.gym.application.domain.exception.OperationNotAllowedException;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.mapper.TrainingMapper;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.training.GetTrainingQuery;
import org.n3gd0r.crm.gym.application.ports.in.usecase.training.TrainingUseCase;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainingtype.TrainingTypeRepository;
import org.n3gd0r.crm.gym.infrastructure.metrics.GymMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@Slf4j
@RequiredArgsConstructor
public class TrainingService implements TrainingUseCase {
    private final TrainingRepository trainingRepository;
    private final TraineeRepository traineeRepository;
    private final TrainingTypeRepository trainingTypes;
    private final ProfileAuthentication authentication;
    private final InputValidation validation;
    private final GymMetrics metrics;
    @Setter(onMethod_ = @Autowired)
    private TrainingMapper mapper;

    @Override
    @Transactional
    public Training addTraining(String username, CreateTrainingCommand command) {
        validation.validate(command);
        if (!username.equals(command.traineeUsername()) && !username.equals(command.trainerUsername())) {
            throw new OperationNotAllowedException("Only the trainee or the trainer of a training can add it");
        }
        var trainee = authentication.trainee(command.traineeUsername());
        var trainer = authentication.trainer(command.trainerUsername());
        Training training = mapper.toTraining(command, trainee.getUserId(), trainer.getUserId(),
                trainer.getSpecialization());
        trainingRepository.persist(training);
        var assigned = traineeRepository.findAssignedTrainers(trainee.getUserId()).stream()
                .map(Trainer::getUsername).toList();
        if (!assigned.contains(trainer.getUsername())) {
            traineeRepository.updateTrainers(trainee.getUserId(), Stream.concat(assigned.stream(), Stream.of(trainer.getUsername())).toList());
        }
        metrics.recordTrainingCreated();
        log.info("Created training record with ID {}", training.getId());
        return training;
    }

    @Override
    @Transactional(readOnly = true)
    public Training getTraining(GetTrainingQuery query) {
        validation.validate(query);
        log.debug("Selecting training record with ID {}", query.trainingId());
        return trainingRepository.getEntity(query.trainingId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingType> getTrainingTypes() {
        return trainingTypes.findAll();
    }
}
