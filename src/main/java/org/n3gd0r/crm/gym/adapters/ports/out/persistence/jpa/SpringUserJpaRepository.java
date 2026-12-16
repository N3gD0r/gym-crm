package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.UserData;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;
import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface SpringUserJpaRepository extends Repository<UserData, Long> {
    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserData> findByUsername(String username);

    UserData save(UserData user);
}
