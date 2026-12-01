package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.InheritConfiguration;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TraineeData;
import org.n3gd0r.crm.gym.application.domain.model.Trainee;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface TraineeJpaMapper {
    @Mapping(target = "id", source = "userId")
    @Mapping(target = "user.id", ignore = true)
    @Mapping(target = "user.version", ignore = true)
    @Mapping(target = "user.firstname", source = "firstname")
    @Mapping(target = "user.lastname", source = "lastname")
    @Mapping(target = "user.username", source = "username")
    @Mapping(target = "user.password", source = "password")
    @Mapping(target = "user.active", source = "active")
    @Mapping(target = "trainers", ignore = true)
    @Mapping(target = "trainings", ignore = true)
    TraineeData toJpa(Trainee domain);

    @InheritConfiguration(name = "toJpa")
    void update(Trainee domain, @MappingTarget TraineeData entity);

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "firstname", source = "user.firstname")
    @Mapping(target = "lastname", source = "user.lastname")
    @Mapping(target = "username", source = "user.username")
    @Mapping(target = "password", source = "user.password")
    @Mapping(target = "active", source = "user.active")
    Trainee toDomain(TraineeData jpa);
}
