package com.charge.backend.domain;

/**
 * Méthode d'exécution d'un bloc (atelier). Portée par le BLOC et non par la séance entière :
 * une même séance peut enchaîner un bloc en cluster lourd, un bloc en superset et un circuit.
 *
 * - SIMPLE    : un exercice à la fois, récupération après chaque série.
 * - SUPERSET  : les exercices du bloc s'enchaînent sans repos ; la récupération n'est prise
 *               qu'une fois le bloc terminé, avant de repartir pour un tour.
 * - CIRCUIT   : les exercices s'enchaînent avec une récupération après CHAQUE exercice
 *               (ancien mode "ATELIER").
 * - CLUSTER   : la série est fractionnée en grappes de repsPerCluster répétitions, séparées
 *               par intraRestSeconds de repos INTRA-série ; recoveryTimeSeconds s'applique
 *               entre les séries complètes.
 *               Exemple : 5 séries de 3 x 1 rep à 85 %, 20 s entre les reps, 3 min entre les séries.
 * - CONTRASTE : alternance charge lourde / mouvement explosif au sein du bloc.
 */
public enum BlockMethod {
    SIMPLE,
    SUPERSET,
    CIRCUIT,
    CLUSTER,
    CONTRASTE
}
