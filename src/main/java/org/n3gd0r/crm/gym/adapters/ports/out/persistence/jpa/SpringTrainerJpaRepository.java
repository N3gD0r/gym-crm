package org.n3gd0r.crm.gym.adapters.ports.out.persistence.jpa;

import org.n3gd0r.crm.gym.adapters.ports.out.persistence.model.TrainerData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface SpringTrainerJpaRepository extends JpaRepository<TrainerData, Long> {
    Optional<TrainerData> findByUserUsername(String username);

    @Query("""
            select t from trainer t where t.user.active = true and t not in
            (select assigned from trainee p join p.trainers assigned where p.id = :traineeId)
            order by t.user.username
            """)
    List<TrainerData> findUnassigned(Long traineeId);
}
