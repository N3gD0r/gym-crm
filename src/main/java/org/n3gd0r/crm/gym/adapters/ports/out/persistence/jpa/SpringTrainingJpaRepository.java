package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainingData;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringTrainingJpaRepository extends JpaRepository<TrainingData, Long> {

}
