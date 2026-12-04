package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTrainingTypeJpaRepository;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.out.trainingtype.TrainingTypeRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrainingTypeJpaRepository implements TrainingTypeRepository {
    private final SpringTrainingTypeJpaRepository repository;

    @Override
    public List<TrainingType> findAll() {
        return repository.findAllByOrderByIdAsc().stream()
                .map(data -> TrainingType.valueOf(data.getTrainingType()))
                .toList();
    }
}
