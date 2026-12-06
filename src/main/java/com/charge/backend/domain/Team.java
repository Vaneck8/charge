package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Équipe créée par un préparateur pour regrouper ses joueurs (ex. « U19 », « Gardiens »). */
@Entity
@Table(
        name = "teams",
        uniqueConstraints = @UniqueConstraint(name = "uk_team_coach_name", columnNames = {"coach_id", "name"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    /** Couleur d'affichage au format #RRGGBB (optionnelle). */
    @Column(length = 7)
    private String color;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coach_id", nullable = false)
    private User coach;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
