package org.n3gd0r.crm.gym.adapters.ports.in.web.response;

import org.springframework.hateoas.server.core.Relation;

@Relation(itemRelation = "trainingType", collectionRelation = "trainingTypes")
public record TrainingTypeResponse(Long id, String trainingType) {
}
