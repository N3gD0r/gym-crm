package org.n3gd0r.crm.gym.application.domain.service;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InputValidation {
    private final Validator validator;

    public <T> T validate(T input) {
        Objects.requireNonNull(input, "Input is required");
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return input;
    }
}
