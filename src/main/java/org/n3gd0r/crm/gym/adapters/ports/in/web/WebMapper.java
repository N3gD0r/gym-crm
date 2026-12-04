package org.n3gd0r.crm.gym.adapters.ports.in.web;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.*;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.*;
import org.n3gd0r.crm.gym.application.domain.model.*;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.CreateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.UpdateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.CreateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.UpdateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;

import java.util.List;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface WebMapper {
    Credentials credentials(User user);

    @Mapping(target = "firstName", source = "firstname")
    @Mapping(target = "lastName", source = "lastname")
    TrainerSummary trainerSummary(Trainer trainer);

    List<TrainerSummary> trainerSummaries(List<Trainer> trainers);

    @Mapping(target = "firstName", source = "firstname")
    @Mapping(target = "lastName", source = "lastname")
    TraineeSummary traineeSummary(Trainee trainee);

    @Mapping(target = "username", source = "trainee.username")
    @Mapping(target = "firstName", source = "trainee.firstname")
    @Mapping(target = "lastName", source = "trainee.lastname")
    @Mapping(target = "dateOfBirth", source = "trainee.dateOfBirth")
    @Mapping(target = "address", source = "trainee.address")
    @Mapping(target = "isActive", source = "trainee.active")
    TraineeProfileResponse traineeProfile(TraineeProfile profile);

    @Mapping(target = "username", source = "trainer.username")
    @Mapping(target = "firstName", source = "trainer.firstname")
    @Mapping(target = "lastName", source = "trainer.lastname")
    @Mapping(target = "specialization", source = "trainer.specialization")
    @Mapping(target = "isActive", source = "trainer.active")
    TrainerProfileResponse trainerProfile(TrainerProfile profile);

    @Mapping(target = "trainingName", source = "name")
    @Mapping(target = "trainingDuration", source = "duration")
    @Mapping(target = "trainerName", source = "trainerUsername")
    TraineeTrainingResponse traineeTraining(Training training);

    List<TraineeTrainingResponse> traineeTrainings(List<Training> trainings);

    @Mapping(target = "trainingName", source = "name")
    @Mapping(target = "trainingDuration", source = "duration")
    @Mapping(target = "traineeName", source = "traineeUsername")
    TrainerTrainingResponse trainerTraining(Training training);

    List<TrainerTrainingResponse> trainerTrainings(List<Training> trainings);

    default TrainingTypeResponse trainingType(TrainingType type) {
        return new TrainingTypeResponse(type.id, type.name());
    }

    List<TrainingTypeResponse> trainingTypes(List<TrainingType> types);

    default CreateTraineeCommand toCommand(TraineeRegistrationRequest request) {
        return new CreateTraineeCommand(request.firstName(), request.lastName(), request.address(),
                request.dateOfBirth(), true);
    }

    default CreateTrainerCommand toCommand(TrainerRegistrationRequest request) {
        return new CreateTrainerCommand(request.firstName(), request.lastName(), request.specialization(), true);
    }

    default UpdateTraineeCommand toCommand(UpdateTraineeRequest request) {
        return new UpdateTraineeCommand(request.firstName(), request.lastName(), request.address(),
                request.dateOfBirth(), request.isActive());
    }

    default UpdateTrainerCommand toCommand(UpdateTrainerRequest request) {
        return new UpdateTrainerCommand(request.firstName(), request.lastName(), request.isActive());
    }

    default CreateTrainingCommand toCommand(AddTrainingRequest request) {
        return new CreateTrainingCommand(request.traineeUsername(), request.trainerUsername(), request.trainingName(),
                request.trainingDate(), request.trainingDuration());
    }

    default ChangeUserPasswordCommand toCommand(ChangePasswordRequest request) {
        return new ChangeUserPasswordCommand(request.username(), request.oldPassword(), request.newPassword());
    }
}
