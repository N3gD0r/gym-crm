package org.n3gd0r.crm.gym.adapters.ports.out.inmemory;

import org.n3gd0r.crm.gym.application.domain.exception.TraineeNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;
import org.n3gd0r.crm.gym.application.domain.model.User;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

import java.util.Map;
import java.util.Objects;

@Repository("InMemoryTraineeRepository")
@Profile("inmemory")
public class TraineeDao extends GymDao<Trainee> {
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public TraineeDao(@Qualifier("TraineeTable") Map<Long, Trainee> table, PasswordEncoder passwordEncoder) {
        super(table, Trainee.class, User::getUserId, User::setUserId, TraineeNotFoundException::new);
        this.passwordEncoder = passwordEncoder;
    }

    TraineeDao(Map<Long, Trainee> table) {
        this(table, PasswordEncoderFactories.createDelegatingPasswordEncoder());
    }

    @Override
    public void persist(Trainee trainee) {
        if (trainee == null) {
            super.persist(null);
            return;
        }
        String oldPassword = trainee.getUserId() == null || table.get(trainee.getUserId()) == null
                ? null : table.get(trainee.getUserId()).getPassword();
        Trainee stored = copy(trainee, encodedPassword(trainee.getPassword(), oldPassword));
        super.persist(stored);
        trainee.setUserId(stored.getUserId());
    }

    boolean insertSeed(Trainee trainee) {
        return super.insertSeed(copy(trainee, encode(trainee.getPassword())));
    }

    private String encodedPassword(String password, String oldPassword) {
        return Objects.equals(password, oldPassword) ? password : encode(password);
    }

    private String encode(String password) {
        return password == null ? null : passwordEncoder.encode(password);
    }

    private static Trainee copy(Trainee source, String password) {
        var stored = new Trainee(source.getFirstname(), source.getLastname(), source.getAddress(),
                source.getDateOfBirth(), source.isActive());
        stored.setUserId(source.getUserId());
        stored.setUsername(source.getUsername());
        stored.setPassword(password);
        return stored;
    }
}
