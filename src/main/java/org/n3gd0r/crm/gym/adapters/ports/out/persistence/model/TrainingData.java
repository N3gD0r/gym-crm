package org.n3gd0r.crm.gym.adapters.ports.out.persistence.model;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity(name = "training")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainingData {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private String name;
    private Integer duration;
    private LocalDate trainingDate;
    @ManyToOne
    @JoinColumn(name = "trainer_id")
    private TrainerData trainer;
    @ManyToOne
    @JoinColumn(name = "trainer_id")
    private TraineeData trainee;
    @OneToOne
    private TrainingTypeData trainingType;
}
