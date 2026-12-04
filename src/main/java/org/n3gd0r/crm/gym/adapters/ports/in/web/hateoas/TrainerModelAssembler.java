package org.n3gd0r.crm.gym.adapters.ports.in.web.hateoas;

import org.n3gd0r.crm.gym.adapters.ports.in.web.controllers.TrainerController;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TrainerProfileResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public record TrainerModelAssembler(String version)
        implements RepresentationModelAssembler<TrainerProfileResponse, EntityModel<TrainerProfileResponse>> {
    @Override
    public EntityModel<TrainerProfileResponse> toModel(TrainerProfileResponse trainer) {
        var controller = methodOn(TrainerController.class);
        return EntityModel.of(trainer,
                linkTo(controller.getProfile(version, trainer.username())).withSelfRel(),
                linkTo(controller.getTrainings(version, trainer.username(), null, null, null)).withRel("trainings"),
                linkTo(controller.changeStatus(version, trainer.username(), null)).withRel("status"));
    }
}
