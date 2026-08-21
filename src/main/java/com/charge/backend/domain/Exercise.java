package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Exercice assigné à un joueur. C'est une COPIE PLATE, figée au moment de l'assignation :
 * modifier le programme après coup ne change pas les séances déjà envoyées.
 *
 * ATTENTION : tout nouveau champ ajouté ici doit aussi être recopié dans
 * ProgramService.assignToPlayers(). Le builder Lombok ne signale pas un champ oublié —
 * le joueur recevrait simplement une séance amputée, sans aucune erreur.
 */
@Entity
@Table(name = "exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    /**
     * Nom EXACT de l'entrée de fiche servant à résoudre le 1RM du joueur, recopié depuis le
     * programme. Null = pas de charge suggérée. Jamais déduit du titre.
     */
    private String referenceExerciseName;

    private Integer sets;

    /** Chaîne libre pour rester flexible : "8", "45 s", "1"... */
    private String reps;

    /** Tempo d'exécution au format 4 temps : excentrique-pause basse-concentrique-pause haute (ex. "3-1-1-0", "4-0-X-0"). */
    private String tempo;

    /** Régime de contraction demandé. Null = concentrique classique. */
    @Enumerated(EnumType.STRING)
    private ContractionRegime regime;

    /** Durée du maintien isométrique en secondes (ex. 8). Pertinent si regime = ISOMETRIQUE. */
    private Integer isoHoldSeconds;

    /** Nombre de répétitions par grappe, en méthode CLUSTER (ex. 1 pour du 3 x 1). */
    private Integer repsPerCluster;

    /** Repos INTRA-série entre deux grappes d'un cluster, en secondes (ex. 20). */
    private Integer intraRestSeconds;

    /** Charge de travail en kilogrammes, donnée par le préparateur (ex. 60.0 pour 60 kg). */
    private Double loadKg;

    private String videoUrl;

    /** Consigne d'exécution et critère d'arrêt, affichée au joueur au même niveau que la charge. */
    @Column(length = 500)
    private String consigne;

    /** Temps de récupération (en secondes) après cet exercice précis, noté par le préparateur. */
    private Integer recoveryTimeSeconds;

    /**
     * OBSOLÈTE — remplacé par blockMethod. Conservé pour lire les exercices assignés avant la
     * bascule. Utiliser {@link #resolvedMethod()} et non ce champ.
     */
    @Deprecated
    @Enumerated(EnumType.STRING)
    private SessionType sessionType;

    /** Méthode d'exécution du bloc auquel appartient cet exercice, recopiée depuis le programme. */
    @Enumerated(EnumType.STRING)
    private BlockMethod blockMethod;

    /** Phase de séance : échauffement ou corps de séance. */
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ExercisePhase phase = ExercisePhase.PRINCIPAL;

    /**
     * Durée totale de l'échauffement en minutes, recopiée depuis le programme sur CHAQUE
     * exercice d'échauffement (même valeur partout). Dénormalisé volontairement, comme
     * blockRecoveryTimeSeconds : la séance du joueur reste lisible sans jointure.
     * Null pour les exercices de phase PRINCIPAL.
     */
    private Integer warmupDurationMinutes;

    /** Numéro de l'atelier (bloc) auquel appartient cet exercice au sein de la séance (1, 2, 3...). L'échauffement porte 0. */
    private Integer blockIndex;

    /** Temps de récupération (en secondes) une fois tout l'atelier (bloc) terminé, avant de reprendre un tour. */
    private Integer blockRecoveryTimeSeconds;

    /** Date à laquelle l'exercice doit être réalisé. Aujourd'hui par défaut si non précisée. */
    @Column(nullable = false)
    private LocalDate scheduledFor;

    @Column(nullable = false)
    @Builder.Default
    private boolean done = false;

    /** Ressenti à l'effort (échelle de Borg CR10, 0 à 10) noté par le joueur juste après cet exercice précis. */
    private Integer exerciseRpe;

    /** Suppression logique : l'exercice reste en base (historique de charge, RPE) mais n'apparaît plus nulle part. */
    @Column(nullable = false)
    @Builder.Default
    private boolean archived = false;

    /** Programme (modèle réutilisable) à l'origine de cet exercice, si assigné via un programme. Null si assigné directement. */
    private Long sourceProgramId;

    /** Séance d'entraînement à laquelle appartient cet exercice (un joueur peut avoir plusieurs séances/jour). */
    private Long sessionId;

    /** Numéro de la séance dans la journée (1, 2...), recopié depuis la séance pour un affichage simple côté coach. */
    private Integer sessionNumber;

    /** Pourcentage du 1RM auquel le joueur doit travailler cet exercice (ex. 75 pour 75% du 1RM), donné par le préparateur. */
    private Integer percentRm;

    /** Ressenti du joueur sur la charge donnée par le coach : TOO_HEAVY, PERFECT ou TOO_LIGHT. */
    private String loadFeedback;

    /** Commentaire libre du joueur sur la charge (ex. "je pouvais encore faire 2 à 3 répétitions de plus"). */
    @Column(length = 300)
    private String loadComment;

    /** Ordre d'affichage de l'exercice au sein de son atelier (modifiable par le coach). Null = trié par date de création. */
    private Integer orderIndex;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private User player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id", nullable = false)
    private User assignedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant completedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        if (this.scheduledFor == null) {
            this.scheduledFor = LocalDate.now();
        }
    }

    /**
     * Phase effective. Les exercices assignés avant l'ajout de la colonne ont phase à NULL
     * en base (ddl-auto ajoute une colonne nullable, la valeur par défaut Lombok ne s'applique
     * qu'aux objets neufs) : ils sont traités comme du corps de séance.
     */
    @Transient
    public ExercisePhase resolvedPhase() {
        return phase != null ? phase : ExercisePhase.PRINCIPAL;
    }

    /**
     * Méthode effective : celle enregistrée, ou à défaut celle déduite de l'ancien sessionType
     * (rétrocompatibilité), ou SIMPLE en dernier recours.
     */
    @Transient
    public BlockMethod resolvedMethod() {
        if (blockMethod != null) {
            return blockMethod;
        }
        if (sessionType != null) {
            return sessionType.toBlockMethod();
        }
        return BlockMethod.SIMPLE;
    }
}
