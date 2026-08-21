package com.charge.backend.domain;

/**
 * Phase de la séance à laquelle appartient l'exercice reçu par le joueur.
 * L'échauffement est affiché en tête de séance, avant les ateliers, et n'entre pas
 * dans le calcul du tonnage.
 */
public enum ExercisePhase {
    ECHAUFFEMENT,
    PRINCIPAL
}
