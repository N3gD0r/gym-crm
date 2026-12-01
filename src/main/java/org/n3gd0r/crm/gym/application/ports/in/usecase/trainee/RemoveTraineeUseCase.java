package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface RemoveTraineeUseCase {
    void removeTrainee(MatchProfile credentials);
}
