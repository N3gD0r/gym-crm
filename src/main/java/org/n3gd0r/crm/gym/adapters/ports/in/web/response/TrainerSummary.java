package org.n3gd0r.crm.gym.adapters.ports.in.web.response;

import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.springframework.hateoas.server.core.Relation;

@Relation(itemRelation = "trainer", collectionRelation = "trainers")
public record TrainerSummary(String username, String firstName, String lastName, TrainingType specialization) {
}
