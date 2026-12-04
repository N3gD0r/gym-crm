package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTrainingJpaRepository;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TraineeData;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainerData;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingData;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingTypeData;
import org.n3gd0r.crm.gym.application.domain.exception.TrainingNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.ports.out.training.TrainingRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Primary
@Repository
@Transactional
@RequiredArgsConstructor
public class TrainingJpaRepository implements TrainingRepository {
    private final SpringTrainingJpaRepository repository;
    private final EntityManager entityManager;

    @Override
    public Training getEntity(Long id) {
        return toDomain(repository.findById(id).orElseThrow(() -> new TrainingNotFoundException(id)));
    }

    @Override
    public void persist(Training training) {
        var data = training.getId() == null ? new TrainingData() : repository.findById(training.getId())
                .orElseThrow(() -> new TrainingNotFoundException(training.getId()));
        data.setName(training.getName());
        data.setDuration(training.getDuration());
        data.setTrainingDate(training.getTrainingDate());
        data.setTrainee(entityManager.getReference(TraineeData.class, training.getTraineeId()));
        data.setTrainer(entityManager.getReference(TrainerData.class, training.getTrainerId()));
        data.setTrainingType(entityManager.getReference(TrainingTypeData.class, training.getTrainingType().id));
        training.setId(repository.saveAndFlush(data).getId());
    }

    @Override
    public void remove(Training training) {
        repository.deleteById(training.getId());
    }

    @Override
    public List<Training> findByTrainee(String username, TrainingCriteria criteria) {
        return find("trainee", "trainer", username, criteria);
    }

    @Override
    public List<Training> findByTrainer(String username, LocalDate fromDate, LocalDate toDate, String traineeName) {
        return find("trainer", "trainee", username, new TrainingCriteria(fromDate, toDate, traineeName, null));
    }

    private List<Training> find(String owner, String participant, String username, TrainingCriteria criteria) {
        Specification<TrainingData> specification = (root, query, builder) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(builder.equal(root.get(owner).get("user").get("username"), username));
            if (criteria.fromDate() != null) {
                filters.add(builder.greaterThanOrEqualTo(root.get("trainingDate"), criteria.fromDate()));
            }
            if (criteria.toDate() != null) {
                filters.add(builder.lessThanOrEqualTo(root.get("trainingDate"), criteria.toDate()));
            }
            if (criteria.participantName() != null && !criteria.participantName().isBlank()) {
                var user = root.get(participant).get("user");
                var fullName = builder.concat(builder.concat(user.get("firstname"), " "), user.get("lastname"));
                filters.add(builder.or(builder.equal(user.get("username"), criteria.participantName()),
                        builder.equal(fullName, criteria.participantName())));
            }
            if (criteria.trainingType() != null) {
                filters.add(builder.equal(root.get("trainingType").get("id"), criteria.trainingType().id));
            }
            return builder.and(filters.toArray(Predicate[]::new));
        };
        return repository.findAll(specification, Sort.by("trainingDate", "id")).stream()
                .map(this::toDomain).toList();
    }

    private Training toDomain(TrainingData data) {
        var training = new Training(data.getId(), data.getTrainee().getId(), data.getTrainer().getId(),
                data.getName(), TrainingType.valueOf(data.getTrainingType().getTrainingType()),
                data.getTrainingDate(), data.getDuration());
        training.setTraineeUsername(data.getTrainee().getUser().getUsername());
        training.setTrainerUsername(data.getTrainer().getUser().getUsername());
        return training;
    }
}
