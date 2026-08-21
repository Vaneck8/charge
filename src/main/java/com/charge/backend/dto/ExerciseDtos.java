package com.charge.backend.dto;

import com.charge.backend.domain.BlockMethod;
import com.charge.backend.domain.ContractionRegime;
import com.charge.backend.domain.ExercisePhase;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public class ExerciseDtos {

    public record CreateExerciseRequest(
            @NotBlank String title,
            /** Nom EXACT de l'entrée de fiche servant à résoudre le 1RM. Null = pas de charge suggérée. */
            String referenceExerciseName,
            @Min(1) Integer sets,
            String reps,
            /** Tempo d'exécution au format 4 temps (ex. "3-1-1-0", "4-0-X-0"). */
            String tempo,
            ContractionRegime regime,
            @Min(1) Integer isoHoldSeconds,
            @Min(1) Integer repsPerCluster,
            @Min(1) Integer intraRestSeconds,
            /** Charge de travail en kilogrammes (ex. 60.0 pour 60 kg). */
            Double loadKg,
            String videoUrl,
            @Size(max = 500) String consigne,
            LocalDate scheduledFor,
            /** Temps de récupération (en secondes) entre deux séries de cet exercice. */
            @Min(0) Integer recoveryTimeSeconds,
            /** Méthode du bloc : SIMPLE, SUPERSET, CIRCUIT, CLUSTER, CONTRASTE. */
            BlockMethod blockMethod,
            /** Numéro de l'atelier (bloc) auquel appartient cet exercice (optionnel pour un exercice isolé). */
            Integer blockIndex,
            /** Temps de récupération (en secondes) une fois l'atelier terminé. */
            @Min(0) Integer blockRecoveryTimeSeconds,
            /** Pourcentage du 1RM auquel le joueur doit travailler (ex. 75 pour 75%). */
            @Min(0) @Max(100) Integer percentRm
    ) {}

    public record UpdateExerciseRequest(
            @NotBlank String title,
            String referenceExerciseName,
            @Min(1) Integer sets,
            String reps,
            String tempo,
            ContractionRegime regime,
            @Min(1) Integer isoHoldSeconds,
            @Min(1) Integer repsPerCluster,
            @Min(1) Integer intraRestSeconds,
            Double loadKg,
            String videoUrl,
            @Size(max = 500) String consigne,
            LocalDate scheduledFor,
            @Min(0) Integer recoveryTimeSeconds,
            BlockMethod blockMethod,
            Integer blockIndex,
            @Min(0) Integer blockRecoveryTimeSeconds,
            @Min(0) @Max(100) Integer percentRm
    ) {}

    public record ExerciseResponse(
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
            LocalDate scheduledFor,
            boolean done,
            Long playerId,
            Instant createdAt,
            Instant completedAt,
            Integer recoveryTimeSeconds,
            /** Méthode effective du bloc (jamais null en sortie : SIMPLE par défaut). */
            BlockMethod blockMethod,
            /** ECHAUFFEMENT ou PRINCIPAL. */
            ExercisePhase phase,
            /** Durée totale de l'échauffement en minutes. Renseigné seulement si phase = ECHAUFFEMENT. */
            Integer warmupDurationMinutes,
            Integer blockIndex,
            Integer blockRecoveryTimeSeconds,
            Integer exerciseRpe,
            Long sessionId,
            Integer sessionNumber,
            Integer percentRm,
            String loadFeedback,
            String loadComment,
            Integer orderIndex
    ) {}

    /** Le joueur note son ressenti (0 à 10) et, en option, son ressenti sur la charge donnée juste après avoir terminé cet exercice précis. */
    public record SubmitExerciseRpeRequest(
            @NotNull @Min(0) @Max(10) Integer rpe,
            /** TOO_HEAVY, PERFECT ou TOO_LIGHT — optionnel. */
            String loadFeedback,
            @Size(max = 300) String loadComment
    ) {}

    /** Le coach réordonne les exercices d'un atelier : liste des ID dans le nouvel ordre souhaité. */
    public record ReorderExercisesRequest(
            @NotNull java.util.List<Long> orderedExerciseIds
    ) {}
}
