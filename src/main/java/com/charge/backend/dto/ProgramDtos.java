package com.charge.backend.dto;

import com.charge.backend.domain.BlockMethod;
import com.charge.backend.domain.ContractionRegime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProgramDtos {

    // ---------------------------------------------------------------- Échauffement

    /** Un exercice d'échauffement saisi librement par le préparateur. */
    public record WarmupExerciseRequest(
            @NotBlank String title,
            @Min(1) Integer sets,
            /** Chaîne libre : "10", "30 s", "10 par côté"... */
            String reps,
            String videoUrl,
            @Size(max = 500) String consigne
    ) {}

    public record WarmupExerciseResponse(
            Long id, String title, Integer sets, String reps, String videoUrl, String consigne, Integer orderIndex
    ) {}

    // ---------------------------------------------------------------- Corps de séance

    public record ProgramExerciseRequest(
            @NotBlank String title,
            /**
             * Nom EXACT de l'entrée de fiche servant à résoudre le 1RM du joueur.
             * Null = aucune charge suggérée. Ne jamais déduire du titre.
             */
            String referenceExerciseName,
            @Min(1) Integer sets,
            String reps,
            /** Tempo d'exécution au format 4 temps (ex. "3-1-1-0", "4-0-X-0"). */
            String tempo,
            /** CONCENTRIQUE, EXCENTRIQUE, ISOMETRIQUE ou PLIOMETRIQUE. Null = concentrique classique. */
            ContractionRegime regime,
            /** Durée du maintien isométrique en secondes (ex. 8). */
            @Min(1) Integer isoHoldSeconds,
            /** Répétitions par grappe en méthode CLUSTER (ex. 1 pour du 3 x 1). */
            @Min(1) Integer repsPerCluster,
            /** Repos INTRA-série entre deux grappes, en secondes (ex. 20). */
            @Min(1) Integer intraRestSeconds,
            /** Charge de travail en kilogrammes (ex. 60.0 pour 60 kg). */
            Double loadKg,
            String videoUrl,
            /** Consigne d'exécution et critère d'arrêt affichés au joueur. */
            @Size(max = 500) String consigne,
            /** Temps de récupération (en secondes) entre deux séries complètes de cet exercice. */
            @Min(0) Integer recoveryTimeSeconds,
            /** Pourcentage du 1RM auquel le joueur doit travailler (ex. 75 pour 75%). */
            @Min(0) @Max(100) Integer percentRm
    ) {}

    /** Un bloc ("atelier") : 2, 3 exercices ou plus, enchaînés ensemble avant de récupérer. */
    public record ProgramBlockRequest(
            /** SIMPLE, SUPERSET, CIRCUIT, CLUSTER ou CONTRASTE. */
            @NotNull BlockMethod blockMethod,
            /** Nom du bloc, optionnel (ex. "Force max bas du corps"). */
            String label,
            /** Temps de récupération (en secondes) une fois le bloc terminé, avant de reprendre un tour. */
            @Min(0) Integer recoveryTimeSeconds,
            @NotEmpty List<@Valid ProgramExerciseRequest> exercises
    ) {}

    public record CreateProgramRequest(
            @NotBlank String name,
            String description,
            /** Durée totale de l'échauffement en minutes (ex. 15, 30). Null = pas d'échauffement. */
            @Min(1) @Max(120) Integer warmupDurationMinutes,
            /** Exercices d'échauffement, dans l'ordre. Peut être vide. */
            List<@Valid WarmupExerciseRequest> warmupExercises,
            /** Les ateliers (blocs) de la séance ; le préparateur peut en créer autant qu'il veut. */
            @NotEmpty List<@Valid ProgramBlockRequest> blocks
    ) {}

    public record ProgramExerciseResponse(
            Long id,
            String title,
            String referenceExerciseName,
            Integer sets,
            String reps,
            String tempo,
            ContractionRegime regime,
            Integer isoHoldSeconds,
            Integer repsPerCluster,
            Integer intraRestSeconds,
            Double loadKg,
            String videoUrl,
            String consigne,
            Integer recoveryTimeSeconds,
            Integer percentRm,
            Integer orderIndex
    ) {}

    public record ProgramBlockResponse(
            Long id,
            BlockMethod blockMethod,
            String label,
            Integer recoveryTimeSeconds,
            Integer orderIndex,
            List<ProgramExerciseResponse> exercises
    ) {}

    public record ProgramResponse(
            Long id,
            String name,
            String description,
            Integer warmupDurationMinutes,
            List<WarmupExerciseResponse> warmupExercises,
            List<ProgramBlockResponse> blocks
    ) {}

    public record AssignProgramRequest(@NotEmpty List<Long> playerIds) {}

    /** Résumé du résultat d'assignation : combien d'exercices ont été créés, pour quels joueurs. */
    public record AssignProgramResponse(int playersCount, int exercisesCreatedPerPlayer) {}
}
