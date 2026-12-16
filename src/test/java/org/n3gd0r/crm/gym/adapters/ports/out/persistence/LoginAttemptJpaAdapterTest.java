package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa.SpringUserJpaRepository;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.UserData;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginAttemptJpaAdapterTest {
    @Test
    void locksForFiveMinutesAfterThreeFailuresAndUnlocksAtExpiry() {
        var users = mock(SpringUserJpaRepository.class);
        var user = new UserData();
        user.setUsername("sample.user");
        user.setPassword("{bcrypt}encoded");
        when(users.findByUsername("sample.user")).thenReturn(Optional.of(user));
        var adapter = new LoginAttemptJpaAdapter(users);
        Instant now = Instant.parse("2026-12-15T12:00:00Z");

        adapter.recordFailure("sample.user", now);
        adapter.recordFailure("sample.user", now);
        assertThat(user.getFailedLoginAttempts()).isEqualTo(2);
        assertThat(user.getLockedUntil()).isNull();

        adapter.recordFailure("sample.user", now);
        assertThat(user.getFailedLoginAttempts()).isEqualTo(3);
        assertThat(user.getLockedUntil()).isEqualTo(now.plusSeconds(300));
        assertThat(adapter.isLocked("sample.user", now.plusSeconds(299))).isTrue();
        assertThat(adapter.isLocked("sample.user", now.plusSeconds(300))).isFalse();
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }
}
