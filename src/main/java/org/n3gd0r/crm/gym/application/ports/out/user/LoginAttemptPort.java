package org.n3gd0r.crm.gym.application.ports.out.user;

import java.time.Instant;

public interface LoginAttemptPort {
    boolean isLocked(String username, Instant now);

    void recordFailure(String username, Instant now);

    void reset(String username);
}
