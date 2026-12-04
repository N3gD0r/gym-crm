package org.n3gd0r.crm.gym.adapters.ports.in.web.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.*;

/**
 * Allows the call only when the {@code username} argument is the authenticated user.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("#username == authentication.name")
public @interface OwnProfile {
}
