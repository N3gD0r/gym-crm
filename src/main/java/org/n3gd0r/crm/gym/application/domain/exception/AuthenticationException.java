package org.n3gd0r.crm.gym.application.domain.exception;

public class AuthenticationException extends RuntimeException {
    public AuthenticationException() {
        super("Invalid username or password");
    }
}
