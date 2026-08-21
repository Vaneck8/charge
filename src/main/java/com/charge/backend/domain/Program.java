package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Modèle d'entraînement réutilisable, créé par un préparateur, assignable à plusieurs joueurs. */
@Entity
@Table(name = "programs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    /**
     * OBSOLÈTE — la méthode est désormais portée par chaque bloc (ProgramBlock.blockMethod).
     * Conservé nullable pour lire les programmes créés avant la bascule.
     */
    @Deprecated
    @Enumerated(EnumType.STRING)
    private SessionType sessionType;

    /**
     * Durée totale de l'échauffement en minutes (ex. 15, 30). Null = pas d'échauffement prescrit.
     * C'est une enveloppe de temps, pas la somme des exercices : le joueur voit le compte à rebours
     * global et s'organise dedans.
     */
    private Integer warmupDurationMinutes;

    /** Les exercices d'échauffement, dans l'ordre. Réalisés avant le premier bloc. */
    @OneToMany(mappedBy = "program", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<WarmupExercise> warmupExercises = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coach_id", nullable = false)
    private User coach;

    /** Les blocs (ateliers) de la séance, dans l'ordre. Chaque bloc regroupe les exercices enchaînés ensemble. */
    @OneToMany(mappedBy = "program", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProgramBlock> blocks = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
