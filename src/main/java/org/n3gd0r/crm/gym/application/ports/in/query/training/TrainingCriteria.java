package org.n3gd0r.crm.gym.application.ports.in.query.training;

import java.time.LocalDate;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;

public record TrainingCriteria(LocalDate fromDate, LocalDate toDate, String participantName,
                               TrainingType trainingType) {
    public TrainingCriteria {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("From date must not be after to date");
        }
    }
}
