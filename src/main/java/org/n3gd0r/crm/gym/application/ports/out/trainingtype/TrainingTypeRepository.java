package org.n3gd0r.crm.gym.application.ports.out.trainingtype;

import org.n3gd0r.crm.gym.application.domain.model.TrainingType;

import java.util.List;

public interface TrainingTypeRepository {
    List<TrainingType> findAll();
}
