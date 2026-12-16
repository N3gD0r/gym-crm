package org.n3gd0r.crm.gym.adapters.ports.out.inmemory;

import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.User;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

import java.util.Map;
import java.util.Objects;

@Repository("InMemoryTrainerRepository")
@Profile("inmemory")
public class TrainerDao extends GymDao<Trainer> {
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public TrainerDao(@Qualifier("TrainerTable") Map<Long, Trainer> table, PasswordEncoder passwordEncoder) {
        super(table, Trainer.class, User::getUserId, User::setUserId, TrainerNotFoundException::new);
        this.passwordEncoder = passwordEncoder;
    }

    TrainerDao(Map<Long, Trainer> table) {
        this(table, PasswordEncoderFactories.createDelegatingPasswordEncoder());
    }

    @Override
    public void persist(Trainer trainer) {
        if (trainer == null) {
            super.persist(null);
            return;
        }
        String oldPassword = trainer.getUserId() == null || table.get(trainer.getUserId()) == null
                ? null : table.get(trainer.getUserId()).getPassword();
        Trainer stored = copy(trainer, encodedPassword(trainer.getPassword(), oldPassword));
        super.persist(stored);
        trainer.setUserId(stored.getUserId());
    }

    boolean insertSeed(Trainer trainer) {
        return super.insertSeed(copy(trainer, encode(trainer.getPassword())));
    }

    private String encodedPassword(String password, String oldPassword) {
        return Objects.equals(password, oldPassword) ? password : encode(password);
    }

    private String encode(String password) {
        return password == null ? null : passwordEncoder.encode(password);
    }

    private static Trainer copy(Trainer source, String password) {
        var stored = new Trainer(source.getFirstname(), source.getLastname(), source.isActive(),
                source.getSpecialization());
        stored.setUserId(source.getUserId());
        stored.setUsername(source.getUsername());
        stored.setPassword(password);
        return stored;
    }
}
