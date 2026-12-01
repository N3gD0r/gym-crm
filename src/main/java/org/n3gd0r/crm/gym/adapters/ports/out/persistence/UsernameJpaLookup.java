package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringUserJpaRepository;
import org.n3gd0r.crm.gym.application.ports.out.user.UsernameLookupPort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Primary
@Repository
@RequiredArgsConstructor
public class UsernameJpaLookup implements UsernameLookupPort {
    private final SpringUserJpaRepository repository;

    @Override
    public boolean existsByName(String username) {
        return repository.existsByUsername(username);
    }
}
