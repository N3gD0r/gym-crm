package org.n3gd0r.crm.gym.adapters.ports.in.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.in.web.WebMapper;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.AddTrainingRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TrainingTypeResponse;
import org.n3gd0r.crm.gym.application.ports.in.usecase.training.TrainingUseCase;
import org.springframework.hateoas.CollectionModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Tag(name = "Trainings")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/{version}", version = "1.0")
public class TrainingController {
    private final TrainingUseCase trainingUseCase;
    private final WebMapper mapper;

    @Operation(summary = "Add a training (caller must be its trainee or trainer)")
    @PostMapping("/trainings")
    public ResponseEntity<Void> addTraining(@RequestBody @Valid AddTrainingRequest request, Principal principal) {
        trainingUseCase.addTraining(principal.getName(), mapper.toCommand(request));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get training types")
    @GetMapping("/training-types")
    public CollectionModel<TrainingTypeResponse> getTrainingTypes(@PathVariable String version) {
        var self = linkTo(methodOn(TrainingController.class).getTrainingTypes(version)).withSelfRel();
        return CollectionModel.of(mapper.trainingTypes(trainingUseCase.getTrainingTypes()), self)
                .withFallbackType(TrainingTypeResponse.class);
    }
}
