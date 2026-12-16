package org.n3gd0r.crm.gym.infrastructure.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class GymMetrics {
    private final Counter traineeRegistrations;
    private final Counter trainerRegistrations;
    private final Counter trainingsCreated;
    private final ApplicationEventPublisher eventPublisher;

    public GymMetrics(MeterRegistry meterRegistry, ApplicationEventPublisher eventPublisher) {
        this.traineeRegistrations = Counter.builder("gym.trainee.registrations")
                .description("Number of trainee profiles successfully registered")
                .register(meterRegistry);
        this.trainerRegistrations = Counter.builder("gym.trainer.registrations")
                .description("Number of trainer profiles successfully registered")
                .register(meterRegistry);
        this.trainingsCreated = Counter.builder("gym.training.creations")
                .description("Number of training records successfully created")
                .register(meterRegistry);
        this.eventPublisher = eventPublisher;
    }

    public void recordTraineeRegistration() {
        eventPublisher.publishEvent(new ActivityRecorded(Activity.TRAINEE_REGISTRATION));
    }

    public void recordTrainerRegistration() {
        eventPublisher.publishEvent(new ActivityRecorded(Activity.TRAINER_REGISTRATION));
    }

    public void recordTrainingCreated() {
        eventPublisher.publishEvent(new ActivityRecorded(Activity.TRAINING_CREATED));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void recordCommittedActivity(ActivityRecorded activity) {
        switch (activity.activity()) {
            case TRAINEE_REGISTRATION -> traineeRegistrations.increment();
            case TRAINER_REGISTRATION -> trainerRegistrations.increment();
            case TRAINING_CREATED -> trainingsCreated.increment();
        }
    }

    private enum Activity {
        TRAINEE_REGISTRATION,
        TRAINER_REGISTRATION,
        TRAINING_CREATED
    }

    private record ActivityRecorded(Activity activity) {
    }
}
