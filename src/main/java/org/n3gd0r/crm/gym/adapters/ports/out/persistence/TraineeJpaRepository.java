package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringTraineeJpaRepository;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

@Primary
@Repository
@RequiredArgsConstructor
public class TraineeJpaRepository implements TraineeRepository {
    private final SpringTraineeJpaRepository repository;

    @Override
    public void remove(Trainee entity) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'remove'");
    }

    @Override
    public Trainee getEntity(Long id) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getEntity'");
    }

    @Override
    public void persist(Trainee entity) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'persist'");
    }

}
