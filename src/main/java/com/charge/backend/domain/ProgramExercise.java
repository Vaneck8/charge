package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

/** Un exercice modèle au sein d'un programme (indépendant de tout joueur). */
@Entity
@Table(name = "program_exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "block_id", nullable = false)
    private ProgramBlock block;

    /** Titre affiché au joueur (ex. "Demi-squat barre haute"). */
    @Column(nullable = false)
    private String title;

    /**
     * Nom EXACT de l'entrée de fiche (FicheEntry.exerciseName) servant à résoudre le 1RM du joueur.
     * Choisi par le préparateur dans une liste, jamais deviné à partir du titre.
     * Null = aucune charge suggérée ("charge à définir" côté joueur).
     */
    private String referenceExerciseName;

    private Integer sets;
    private String reps;

    /** Tempo d'exécution au format 4 temps (ex. "3-1-1-0", "4-0-X-0"). */
    private String tempo;

    /** Régime de contraction demandé. Null = concentrique classique. */
    @Enumerated(EnumType.STRING)
    private ContractionRegime regime;

    /** Durée du maintien isométrique en secondes (ex. 8). Pertinent si regime = ISOMETRIQUE. */
    private Integer isoHoldSeconds;

    /**
     * Nombre de répétitions par grappe, en méthode CLUSTER (ex. 1 pour du 3 x 1).
     * Null hors cluster.
     */
    private Integer repsPerCluster;

    /**
     * Repos INTRA-série entre deux grappes d'un cluster, en secondes (ex. 20).
     * À ne pas confondre avec recoveryTimeSeconds, qui est le repos entre deux séries complètes.
     */
    private Integer intraRestSeconds;

    /** Charge de travail en kilogrammes (ex. 60.0 pour 60 kg). */
    private Double loadKg;

    private String videoUrl;

    /**
     * Consigne d'exécution et critère d'arrêt, affichée au joueur au même niveau que la charge
     * (ex. "reste explosif, arrête la série si la vitesse chute").
     * C'est ce qui remplace la voix du préparateur quand le joueur travaille à distance.
     */
    @Column(length = 500)
    private String consigne;

    /** Temps de récupération (en secondes) après cet exercice précis, noté par le préparateur. */
    private Integer recoveryTimeSeconds;

    /** Pourcentage du 1RM auquel le joueur doit travailler cet exercice (ex. 75 pour 75%). */
    private Integer percentRm;

    @Column(nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;
}
