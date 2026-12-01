package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringTrainingJpaRepository extends JpaRepository<TrainingData, Long>,
        JpaSpecificationExecutor<TrainingData> {
}
