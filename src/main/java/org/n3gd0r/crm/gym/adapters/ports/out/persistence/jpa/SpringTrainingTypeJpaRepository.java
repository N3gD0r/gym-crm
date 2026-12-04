package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingTypeData;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface SpringTrainingTypeJpaRepository extends Repository<TrainingTypeData, Long> {
    List<TrainingTypeData> findAllByOrderByIdAsc();
}
