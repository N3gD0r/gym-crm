package org.n3gd0r.crm.gym.adapters.ports.out.persistence;

import org.mapstruct.*;
import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainerData;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;

@Mapper(componentModel = "spring")
public interface TrainerJpaMapper {
    @Mapping(target = "id", source = "userId")
    @Mapping(target = "user.id", ignore = true)
    @Mapping(target = "user.version", ignore = true)
    @Mapping(target = "user.firstname", source = "firstname")
    @Mapping(target = "user.lastname", source = "lastname")
    @Mapping(target = "user.username", source = "username")
    @Mapping(target = "user.password", source = "password")
    @Mapping(target = "user.active", source = "active")
    @Mapping(target = "specialization", ignore = true)
    @Mapping(target = "trainees", ignore = true)
    @Mapping(target = "trainings", ignore = true)
    TrainerData toJpa(Trainer domain);

    @InheritConfiguration(name = "toJpa")
    void update(Trainer domain, @MappingTarget TrainerData entity);

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "firstname", source = "user.firstname")
    @Mapping(target = "lastname", source = "user.lastname")
    @Mapping(target = "username", source = "user.username")
    @Mapping(target = "password", source = "user.password")
    @Mapping(target = "active", source = "user.active")
    @Mapping(target = "specialization", source = "specialization.trainingType")
    Trainer toDomain(TrainerData entity);
}
