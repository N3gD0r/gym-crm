package org.n3gd0r.crm.gym.application.domain.model;

import java.util.List;

public record TrainerProfile(Trainer trainer, List<Trainee> trainees) {
}
