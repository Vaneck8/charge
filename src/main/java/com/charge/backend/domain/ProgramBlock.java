package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Un bloc ("atelier") au sein d'un programme : regroupe les exercices que le joueur enchaîne
 * ensemble avant de récupérer. La méthode d'exécution est portée par le bloc (et non par la
 * séance entière), ce qui permet de mélanger cluster, superset et circuit dans une même séance.
 *
 * Voir {@link BlockMethod} pour le détail de chaque méthode.
 */
@Entity
@Table(name = "program_blocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    /**
     * Méthode d'exécution de ce bloc. Nullable en base pour les blocs créés avant la bascule :
     * utiliser {@link #resolvedMethod()} plutôt que le getter brut.
     */
    @Enumerated(EnumType.STRING)
    private BlockMethod blockMethod;

    /** Temps de récupération (en secondes) une fois le bloc terminé, avant de reprendre un tour. */
    private Integer recoveryTimeSeconds;

    /** Nom du bloc, optionnel (ex. "Force max bas du corps", "Gainage"). */
    private String label;

    @Column(nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;

    @OneToMany(mappedBy = "block", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProgramExercise> exercises = new ArrayList<>();

    /**
     * Méthode effective du bloc : celle qui est enregistrée, ou à défaut celle déduite de
     * l'ancien sessionType du programme (rétrocompatibilité), ou SIMPLE en dernier recours.
     * C'est la seule méthode à utiliser pour décider du comportement d'exécution.
     */
    @Transient
    public BlockMethod resolvedMethod() {
        if (blockMethod != null) {
            return blockMethod;
        }
        if (program != null && program.getSessionType() != null) {
            return program.getSessionType().toBlockMethod();
        }
        return BlockMethod.SIMPLE;
    }
}
