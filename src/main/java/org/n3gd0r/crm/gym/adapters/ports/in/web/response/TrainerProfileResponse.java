package org.n3gd0r.crm.gym.adapters.ports.in.web.response;

import org.n3gd0r.crm.gym.application.domain.model.TrainingType;

import java.util.List;

public record TrainerProfileResponse(
        String username,
        String firstName,
        String lastName,
        TrainingType specialization,
        Boolean isActive,
        List<TraineeSummary> trainees) {
}
