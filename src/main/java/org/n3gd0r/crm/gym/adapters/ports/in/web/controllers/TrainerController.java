package org.n3gd0r.crm.gym.adapters.ports.in.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.in.web.WebMapper;
import org.n3gd0r.crm.gym.adapters.ports.in.web.hateoas.TrainerModelAssembler;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.ActivationRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.TrainerRegistrationRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.UpdateTrainerRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.Credentials;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TrainerProfileResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TrainerTrainingResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.web.security.OwnProfile;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainer.TrainerUseCase;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Tag(name = "Trainers")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/{version}/trainers", version = "1.0")
public class TrainerController {
    private final TrainerUseCase trainerUseCase;
    private final WebMapper mapper;

    @Operation(summary = "Register a trainer and return the generated credentials")
    @ApiResponse(responseCode = "201")
    @SecurityRequirements
    @PostMapping
    public ResponseEntity<EntityModel<Credentials>> register(@PathVariable String version,
                                                             @RequestBody @Valid TrainerRegistrationRequest request) {
        var trainer = trainerUseCase.addTrainer(mapper.toCommand(request));
        var self = linkTo(methodOn(TrainerController.class).getProfile(version, trainer.getUsername())).withSelfRel();
        return ResponseEntity.created(self.toUri()).body(EntityModel.of(mapper.credentials(trainer), self));
    }

    @Operation(summary = "Get trainer profile")
    @OwnProfile
    @GetMapping("/{username}")
    public EntityModel<TrainerProfileResponse> getProfile(@PathVariable String version, @PathVariable String username) {
        return new TrainerModelAssembler(version).toModel(mapper.trainerProfile(trainerUseCase.getTrainer(username)));
    }

    @Operation(summary = "Update trainer profile (specialization is read-only)")
    @OwnProfile
    @PutMapping("/{username}")
    public EntityModel<TrainerProfileResponse> updateProfile(@PathVariable String version, @PathVariable String username,
                                                             @RequestBody @Valid UpdateTrainerRequest request) {
        var profile = trainerUseCase.updateTrainer(username, mapper.toCommand(request));
        return new TrainerModelAssembler(version).toModel(mapper.trainerProfile(profile));
    }

    @Operation(summary = "Activate or deactivate a trainer (not idempotent, 409 if unchanged)")
    @OwnProfile
    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> changeStatus(@PathVariable String version, @PathVariable String username,
                                             @RequestBody @Valid ActivationRequest request) {
        trainerUseCase.changeActive(username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get trainer trainings")
    @OwnProfile
    @GetMapping("/{username}/trainings")
    public CollectionModel<TrainerTrainingResponse> getTrainings(
            @PathVariable String version, @PathVariable String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(required = false) String traineeName) {
        var trainings = mapper.trainerTrainings(trainerUseCase.getTrainings(username, periodFrom, periodTo, traineeName));
        var self = linkTo(methodOn(TrainerController.class)
                .getTrainings(version, username, periodFrom, periodTo, traineeName)).withSelfRel().expand();
        return CollectionModel.of(trainings, self).withFallbackType(TrainerTrainingResponse.class);
    }
}
