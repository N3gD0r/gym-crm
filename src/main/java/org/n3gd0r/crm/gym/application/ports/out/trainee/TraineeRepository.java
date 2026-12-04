package org.n3gd0r.crm.gym.application.ports.out.trainee;

import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.ports.out.GymRepository;

import java.util.List;
import java.util.Optional;

public interface TraineeRepository extends GymRepository<Trainee, Long> {
    Optional<Trainee> findByUsername(String username);
    List<Trainer> findAssignedTrainers(Long traineeId);
    List<Trainer> findUnassignedTrainers(Long traineeId);
    List<Trainer> updateTrainers(Long traineeId, List<String> trainerUsernames);
}
