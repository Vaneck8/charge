package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

/**
 * Un exercice d'échauffement au sein d'un programme. Le préparateur les saisit librement
 * (titre, séries, répétitions, vidéo, consigne) et fixe la durée totale de l'échauffement
 * au niveau du programme (Program.warmupDurationMinutes).
 *
 * Volontairement plus léger qu'un ProgramExercise : pas de %1RM, pas de cluster, pas de
 * régime de contraction — un échauffement ne se prescrit pas en pourcentage du maximum.
 */
@Entity
@Table(name = "warmup_exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WarmupExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(nullable = false)
    private String title;

    private Integer sets;

    /** Chaîne libre : "10", "30 s", "10 par côté", "aller-retour terrain"... */
    private String reps;

    private String videoUrl;

    /** Consigne d'exécution affichée au joueur (ex. "amplitude complète, sans à-coups"). */
    @Column(length = 500)
    private String consigne;

    @Column(nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;
}
