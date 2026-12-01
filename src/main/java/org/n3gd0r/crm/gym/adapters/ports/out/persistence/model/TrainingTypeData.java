package org.n3gd0r.crm.gym.adapters.ports.out.persistence.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity(name = "training_type")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainingTypeData {
    @Id
    private Long id;
    @Column(nullable = false)
    private String trainingType;
}
