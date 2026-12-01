package org.n3gd0r.crm.gym.adapters.ports.out.persistence.model;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity(name = "trainer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainerData {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    @OneToOne(mappedBy = "trainerId")
    private TrainingTypeData specialization;
    @OneToOne(mappedBy = "trainerId")
    private UserData user;
    @OneToMany(mappedBy = "trainer")
    private List<TrainingData> trainings;
    @ManyToMany(mappedBy = "trainees")
    private List<TraineeData> trainees;
}
