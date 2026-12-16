package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTrainerJpaRepository;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainerData;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingTypeData;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;

@Primary
@Repository
@Transactional
@RequiredArgsConstructor
public class TrainerJpaRepository implements TrainerRepository {
    private final SpringTrainerJpaRepository repository;
    private final TrainerJpaMapper mapper;
    private final EntityManager entityManager;
    private final TraineeJpaMapper traineeMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Trainer getEntity(Long id) {
        return mapper.toDomain(required(id));
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        return repository.findByUserUsername(username).map(mapper::toDomain);
    }

    @Override
    public List<Trainee> findAssignedTrainees(Long trainerId) {
        return required(trainerId).getTrainees().stream()
                .sorted(Comparator.comparing(trainee -> trainee.getUser().getUsername()))
                .map(traineeMapper::toDomain).toList();
    }

    @Override
    public void persist(Trainer trainer) {
        TrainerData data;
        if (trainer.getUserId() == null) {
            data = mapper.toJpa(trainer);
            data.getUser().setPassword(passwordEncoder.encode(trainer.getPassword()));
        } else {
            data = required(trainer.getUserId());
            String storedPassword = data.getUser().getPassword();
            mapper.update(trainer, data);
            if (!Objects.equals(storedPassword, trainer.getPassword())) {
                data.getUser().setPassword(passwordEncoder.encode(trainer.getPassword()));
            }
        }
        data.setSpecialization(entityManager.getReference(TrainingTypeData.class, trainer.getSpecialization().id));
        trainer.setUserId(repository.saveAndFlush(data).getId());
    }

    @Override
    public void remove(Trainer trainer) {
        repository.delete(required(trainer.getUserId()));
    }

    private TrainerData required(Long id) {
        return repository.findById(id).orElseThrow(() -> new TrainerNotFoundException(id));
    }
}
