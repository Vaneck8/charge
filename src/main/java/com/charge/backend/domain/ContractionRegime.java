package com.charge.backend.domain;

/**
 * Régime de contraction demandé sur l'exercice. Complète le tempo, qui ne suffit pas à
 * exprimer une isométrie tenue (ex. 8 s de maintien au soulevé de terre).
 */
public enum ContractionRegime {
    CONCENTRIQUE,
    EXCENTRIQUE,
    ISOMETRIQUE,
    PLIOMETRIQUE
}
