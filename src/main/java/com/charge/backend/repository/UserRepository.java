package com.charge.backend.repository;

import com.charge.backend.domain.Role;
import com.charge.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByResetToken(String resetToken);
    boolean existsByEmail(String email);
    List<User> findByCoachIdAndRole(Long coachId, Role role);
    long countByTeamId(Long teamId);

    /** Retire tous les joueurs d'une équipe (avant sa suppression). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update User u set u.team = null where u.team.id = :teamId")
    int clearTeam(@Param("teamId") Long teamId);
}
