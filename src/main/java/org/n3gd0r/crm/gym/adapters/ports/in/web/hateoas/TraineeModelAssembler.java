package org.n3gd0r.crm.gym.adapters.ports.in.web.hateoas;

import org.n3gd0r.crm.gym.adapters.ports.in.web.controllers.TraineeController;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TraineeProfileResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public record TraineeModelAssembler(String version)
        implements RepresentationModelAssembler<TraineeProfileResponse, EntityModel<TraineeProfileResponse>> {
    @Override
    public EntityModel<TraineeProfileResponse> toModel(TraineeProfileResponse trainee) {
        var controller = methodOn(TraineeController.class);
        return EntityModel.of(trainee,
                linkTo(controller.getProfile(version, trainee.username())).withSelfRel(),
                linkTo(controller.getTrainings(version, trainee.username(), null, null, null, null))
                        .withRel("trainings"),
                linkTo(controller.getUnassignedTrainers(version, trainee.username())).withRel("unassigned-trainers"),
                linkTo(controller.updateTrainers(version, trainee.username(), null)).withRel("trainers"),
                linkTo(controller.changeStatus(version, trainee.username(), null)).withRel("status"));
    }
}
