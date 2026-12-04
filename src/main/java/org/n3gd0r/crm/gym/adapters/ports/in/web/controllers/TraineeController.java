package org.n3gd0r.crm.gym.adapters.ports.in.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.in.web.WebMapper;
import org.n3gd0r.crm.gym.adapters.ports.in.web.hateoas.TraineeModelAssembler;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.ActivationRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.TraineeRegistrationRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.UpdateTraineeRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.UpdateTraineeTrainersRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.Credentials;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TraineeProfileResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TraineeTrainingResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TrainerSummary;
import org.n3gd0r.crm.gym.adapters.ports.in.web.security.OwnProfile;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.ports.in.usecase.trainee.TraineeUseCase;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Tag(name = "Trainees")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/{version}/trainees", version = "1.0")
public class TraineeController {
    private final TraineeUseCase traineeUseCase;
    private final WebMapper mapper;

    @Operation(summary = "Register a trainee and return the generated credentials")
    @ApiResponse(responseCode = "201")
    @SecurityRequirements
    @PostMapping
    public ResponseEntity<EntityModel<Credentials>> register(@PathVariable String version,
                                                             @RequestBody @Valid TraineeRegistrationRequest request) {
        var trainee = traineeUseCase.addTrainee(mapper.toCommand(request));
        var self = linkTo(methodOn(TraineeController.class).getProfile(version, trainee.getUsername())).withSelfRel();
        return ResponseEntity.created(self.toUri()).body(EntityModel.of(mapper.credentials(trainee), self));
    }

    @Operation(summary = "Get trainee profile")
    @OwnProfile
    @GetMapping("/{username}")
    public EntityModel<TraineeProfileResponse> getProfile(@PathVariable String version, @PathVariable String username) {
        return new TraineeModelAssembler(version).toModel(mapper.traineeProfile(traineeUseCase.getTrainee(username)));
    }

    @Operation(summary = "Update trainee profile")
    @OwnProfile
    @PutMapping("/{username}")
    public EntityModel<TraineeProfileResponse> updateProfile(@PathVariable String version, @PathVariable String username,
                                                             @RequestBody @Valid UpdateTraineeRequest request) {
        var profile = traineeUseCase.modifyTrainee(username, mapper.toCommand(request));
        return new TraineeModelAssembler(version).toModel(mapper.traineeProfile(profile));
    }

    @Operation(summary = "Activate or deactivate a trainee (not idempotent, 409 if unchanged)")
    @OwnProfile
    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> changeStatus(@PathVariable String version, @PathVariable String username,
                                             @RequestBody @Valid ActivationRequest request) {
        traineeUseCase.changeActive(username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Delete a trainee and its trainings")
    @OwnProfile
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> delete(@PathVariable String username) {
        traineeUseCase.removeTrainee(username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get trainee trainings")
    @OwnProfile
    @GetMapping("/{username}/trainings")
    public CollectionModel<TraineeTrainingResponse> getTrainings(
            @PathVariable String version, @PathVariable String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(required = false) String trainerName,
            @RequestParam(required = false) TrainingType trainingType) {
        var criteria = new TrainingCriteria(periodFrom, periodTo, trainerName, trainingType);
        var trainings = mapper.traineeTrainings(traineeUseCase.getTrainings(username, criteria));
        var self = linkTo(methodOn(TraineeController.class)
                .getTrainings(version, username, periodFrom, periodTo, trainerName, trainingType))
                .withSelfRel().expand();
        return CollectionModel.of(trainings, self).withFallbackType(TraineeTrainingResponse.class);
    }

    @Operation(summary = "Get active trainers not assigned to the trainee")
    @OwnProfile
    @GetMapping("/{username}/unassigned-trainers")
    public CollectionModel<TrainerSummary> getUnassignedTrainers(@PathVariable String version,
                                                                 @PathVariable String username) {
        var trainers = mapper.trainerSummaries(traineeUseCase.getUnassignedTrainers(username));
        var self = linkTo(methodOn(TraineeController.class).getUnassignedTrainers(version, username)).withSelfRel();
        return CollectionModel.of(trainers, self).withFallbackType(TrainerSummary.class);
    }

    @Operation(summary = "Replace the trainee's trainer list")
    @OwnProfile
    @PutMapping("/{username}/trainers")
    public CollectionModel<TrainerSummary> updateTrainers(@PathVariable String version, @PathVariable String username,
                                                          @RequestBody @Valid UpdateTraineeTrainersRequest request) {
        var trainers = mapper.trainerSummaries(traineeUseCase.updateTrainers(username, request.trainerUsernames()));
        var profile = linkTo(methodOn(TraineeController.class).getProfile(version, username)).withRel("profile");
        return CollectionModel.of(trainers, profile).withFallbackType(TrainerSummary.class);
    }
}
