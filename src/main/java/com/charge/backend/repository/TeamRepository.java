package com.charge.backend.repository;

import com.charge.backend.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByCoachIdOrderByNameAsc(Long coachId);
    boolean existsByCoachIdAndNameIgnoreCase(Long coachId, String name);
    boolean existsByCoachIdAndNameIgnoreCaseAndIdNot(Long coachId, String name, Long id);
}
