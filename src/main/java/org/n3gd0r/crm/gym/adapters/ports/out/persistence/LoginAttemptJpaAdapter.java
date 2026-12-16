package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringUserJpaRepository;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.UserData;
import org.n3gd0r.crm.gym.application.ports.out.user.LoginAttemptPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Repository
@RequiredArgsConstructor
@Transactional
public class LoginAttemptJpaAdapter implements LoginAttemptPort {
    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final long LOCK_MINUTES = 5;

    private final SpringUserJpaRepository users;

    @Override
    public boolean isLocked(String username, Instant now) {
        return users.findByUsername(username)
                .map(user -> {
                    if (user.getLockedUntil() == null) {
                        return false;
                    }
                    if (user.getLockedUntil().isAfter(now)) {
                        return true;
                    }
                    clear(user);
                    return false;
                })
                .orElse(false);
    }

    @Override
    public void recordFailure(String username, Instant now) {
        users.findByUsername(username).ifPresent(user -> {
            if (user.getLockedUntil() != null) {
                if (user.getLockedUntil().isAfter(now)) {
                    return;
                }
                clear(user);
            }
            int failedAttempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(failedAttempts);
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(now.plusSeconds(LOCK_MINUTES * 60));
            }
            users.save(user);
        });
    }

    @Override
    public void reset(String username) {
        users.findByUsername(username).ifPresent(user -> {
            if (user.getFailedLoginAttempts() == 0 && user.getLockedUntil() == null) {
                return;
            }
            clear(user);
            users.save(user);
        });
    }

    private static void clear(UserData user) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
    }
}
