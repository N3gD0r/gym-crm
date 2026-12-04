package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTraineeJpaRepository;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTrainerJpaRepository;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TraineeData;
import org.n3gd0r.crm.gym.application.domain.exception.TraineeNotFoundException;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Primary
@Repository
@RequiredArgsConstructor
@Transactional
public class TraineeJpaRepository implements TraineeRepository {
    private final SpringTraineeJpaRepository repository;
    private final SpringTrainerJpaRepository trainers;
    private final TraineeJpaMapper mapper;
    private final TrainerJpaMapper trainerMapper;

    @Override
    public void remove(Trainee entity) {
        repository.delete(required(entity.getUserId()));
    }

    @Override
    public Trainee getEntity(Long id) {
        return mapper.toDomain(required(id));
    }

    @Override
    public void persist(Trainee entity) {
        TraineeData data;
        if (entity.getUserId() == null) {
            data = mapper.toJpa(entity);
        } else {
            data = required(entity.getUserId());
            mapper.update(entity, data);
        }
        entity.setUserId(repository.saveAndFlush(data).getId());
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        return repository.findByUserUsername(username).map(mapper::toDomain);
    }

    @Override
    public List<Trainer> findAssignedTrainers(Long traineeId) {
        return required(traineeId).getTrainers().stream()
                .sorted(Comparator.comparing(trainer -> trainer.getUser().getUsername()))
                .map(trainerMapper::toDomain).toList();
    }

    @Override
    public List<Trainer> findUnassignedTrainers(Long traineeId) {
        required(traineeId);
        return trainers.findUnassigned(traineeId).stream().map(trainerMapper::toDomain).toList();
    }

    @Override
    public List<Trainer> updateTrainers(Long traineeId, List<String> usernames) {
        var selected = usernames.stream().map(username -> trainers.findByUserUsername(username)
                .orElseThrow(() -> new TrainerNotFoundException(username))).toList();
        var trainee = required(traineeId);
        trainee.getTrainers().clear();
        trainee.getTrainers().addAll(selected);
        repository.flush();
        return selected.stream().map(trainerMapper::toDomain).toList();
    }

    private TraineeData required(Long id) {
        return repository.findById(id).orElseThrow(() -> new TraineeNotFoundException(id));
    }
}
