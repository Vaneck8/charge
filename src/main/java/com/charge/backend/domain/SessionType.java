package com.charge.backend.domain;

/**
 * OBSOLÈTE — remplacé par {@link BlockMethod}, porté par chaque bloc.
 *
 * Conservé uniquement pour lire les programmes et les exercices créés avant la bascule :
 * quand blockMethod est null, on retombe sur cette valeur (ATELIER -> CIRCUIT,
 * SUPERSET -> SUPERSET). Ne plus utiliser dans du code neuf ; à supprimer une fois
 * l'ensemble des données migrées.
 */
@Deprecated
public enum SessionType {
    ATELIER,
    SUPERSET;

    /** Traduit l'ancienne valeur vers la nouvelle méthode de bloc. */
    public BlockMethod toBlockMethod() {
        return this == SUPERSET ? BlockMethod.SUPERSET : BlockMethod.CIRCUIT;
    }
}
