package org.n3gd0r.crm.gym.application.ports.out.trainer;

import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.ports.out.GymRepository;

import java.util.List;
import java.util.Optional;

public interface TrainerRepository extends GymRepository<Trainer, Long> {
    Optional<Trainer> findByUsername(String username);
    List<Trainee> findAssignedTrainees(Long trainerId);
}
