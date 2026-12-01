package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.UserData;
import org.springframework.data.repository.Repository;

public interface SpringUserJpaRepository extends Repository<UserData, Long> {
    boolean existsByUsername(String username);
}
