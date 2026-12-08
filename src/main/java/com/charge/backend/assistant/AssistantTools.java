package com.charge.backend.assistant;

import com.charge.backend.domain.BlockMethod;
import com.charge.backend.domain.ContractionRegime;
import com.charge.backend.dto.AlertDtos.PlayerAlert;
import com.charge.backend.dto.FicheDtos.CreateFicheEntryRequest;
import com.charge.backend.dto.FicheDtos.FicheEntryResponse;
import com.charge.backend.dto.PlayerDtos.CreatePlayerRequest;
import com.charge.backend.dto.PlayerDtos.PlayerResponse;
import com.charge.backend.dto.ProgramDtos.AssignProgramRequest;
import com.charge.backend.dto.ProgramDtos.AssignProgramResponse;
import com.charge.backend.dto.ProgramDtos.CreateProgramRequest;
import com.charge.backend.dto.ProgramDtos.ProgramResponse;
import com.charge.backend.dto.TeamDtos.TeamRequest;
import com.charge.backend.dto.TeamDtos.TeamResponse;
import com.charge.backend.exception.ForbiddenOperationException;
import com.charge.backend.exception.ResourceNotFoundException;
import com.charge.backend.service.AlertService;
import com.charge.backend.service.FicheService;
import com.charge.backend.service.PlayerService;
import com.charge.backend.service.ProgramService;
import com.charge.backend.service.TeamService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Outils que Gemini peut appeler. Chaque outil passe par les services existants avec l'identifiant du
 * préparateur connecté : les règles d'appartenance (« ce joueur est-il à moi ? ») s'appliquent donc exactement
 * comme pour l'application. Aucun outil de suppression n'est exposé volontairement.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AssistantTools {

    /** Résultat d'un outil : données renvoyées à Gemini + ligne affichée au préparateur (null pour une simple lecture). */
    public record Outcome(JsonNode data, String summary, boolean ok) {}

    private final PlayerService playerService;
    private final TeamService teamService;
    private final ProgramService programService;
    private final FicheService ficheService;
    private final AlertService alertService;
    private final ObjectMapper mapper;
    private final Validator validator;

    // ------------------------------------------------------------------ Déclarations (schéma Gemini)

    public ArrayNode declarations() {
        ArrayNode list = mapper.createArrayNode();
        list.add(fn("list_players", "Liste les joueurs du préparateur avec leur équipe, leur zone de charge (ACWR), leurs alertes et le check-in du jour. À appeler avant toute action sur un joueur pour obtenir son id.", null));
        list.add(fn("get_player_details", "Détails d'un joueur : alertes actives et fiche de charges (1RM par exercice).",
                object(null, props("playerId", integer("Identifiant du joueur")), "playerId")));
        list.add(fn("list_teams", "Liste les équipes du préparateur avec leur nombre de joueurs.", null));
        list.add(fn("create_team", "Crée une équipe.",
                object(null, props("name", str("Nom de l'équipe, ex. U19"), "color", str("Couleur optionnelle au format #RRGGBB")), "name")));
        list.add(fn("create_player", "Crée le compte d'un joueur. Le mot de passe doit être fourni par le préparateur (8 caractères minimum).",
                object(null, props(
                        "fullName", str("Nom complet"),
                        "email", str("Adresse email du joueur"),
                        "password", str("Mot de passe initial, 8 caractères minimum"),
                        "poste", str("Poste sur le terrain, optionnel"),
                        "teamId", integer("Identifiant de l'équipe du joueur (obligatoire : crée l'équipe avec create_team si elle n'existe pas)")), "fullName", "email", "password", "teamId")));
        list.add(fn("set_player_team", "Place un joueur dans une équipe (ou le retire d'une équipe si teamId est absent).",
                object(null, props("playerId", integer("Identifiant du joueur"), "teamId", integer("Identifiant de l'équipe ; absent = sans équipe")), "playerId")));
        list.add(fn("add_fiche_test", "Enregistre un test de force (charge x répétitions) dans la fiche d'un joueur ; le 1RM est calculé automatiquement.",
                object(null, props(
                        "playerId", integer("Identifiant du joueur"),
                        "exerciseName", str("Nom de l'exercice, ex. Squat"),
                        "weight", number("Charge en kg"),
                        "reps", integer("Nombre de répétitions réalisées")), "playerId", "exerciseName", "weight", "reps")));
        list.add(fn("list_programs", "Liste les programmes d'entraînement du préparateur (id, nom, nombre d'ateliers).", null));
        list.add(fn("create_program", "Crée un programme d'entraînement réutilisable : un échauffement optionnel puis un ou plusieurs ateliers (blocs) contenant des exercices.", programSchema()));
        list.add(fn("assign_program", "Assigne un programme existant à des joueurs (playerIds) et/ou à tous les joueurs d'une équipe (teamId). Les joueurs le voient aussitôt dans leur séance du jour.",
                object(null, props(
                        "programId", integer("Identifiant du programme"),
                        "playerIds", array(integer("Identifiant d'un joueur"), "Joueurs ciblés"),
                        "teamId", integer("Équipe ciblée : tous ses joueurs reçoivent le programme")), "programId")));
        ArrayNode wrapper = mapper.createArrayNode();
        ObjectNode tools = wrapper.addObject();
        tools.set("functionDeclarations", list);
        return wrapper;
    }

    private ObjectNode programSchema() {
        String[] methods = Arrays.stream(BlockMethod.values()).map(Enum::name).toArray(String[]::new);
        String[] regimes = Arrays.stream(ContractionRegime.values()).map(Enum::name).toArray(String[]::new);

        ObjectNode exercise = object("Un exercice du bloc", props(
                "title", str("Nom de l'exercice"),
                "referenceExerciseName", str("Nom EXACT d'une entrée de la fiche du joueur pour calculer la charge via %1RM ; laisser vide sinon"),
                "sets", integer("Nombre de séries"),
                "reps", str("Répétitions, ex. 5 ou 8-10 ou 30 s"),
                "tempo", str("Tempo en 4 temps, ex. 3-1-1-0"),
                "regime", strEnum("Régime de contraction", regimes),
                "isoHoldSeconds", integer("Durée du maintien isométrique en secondes"),
                "repsPerCluster", integer("Répétitions par grappe (méthode CLUSTER)"),
                "intraRestSeconds", integer("Repos entre grappes en secondes"),
                "loadKg", number("Charge de travail fixe en kg"),
                "percentRm", integer("Pourcentage du 1RM (0 à 100)"),
                "recoveryTimeSeconds", integer("Récupération entre deux séries, en secondes"),
                "consigne", str("Consigne d'exécution, 500 caractères maximum")), "title");

        ObjectNode block = object("Un atelier (bloc) d'exercices enchaînés", props(
                "blockMethod", strEnum("Méthode du bloc", methods),
                "label", str("Nom du bloc, optionnel"),
                "recoveryTimeSeconds", integer("Récupération après le bloc, en secondes"),
                "exercises", array(exercise, "Exercices du bloc (au moins un)")), "blockMethod", "exercises");

        ObjectNode warmup = object("Un exercice d'échauffement", props(
                "title", str("Nom de l'exercice"),
                "sets", integer("Séries"),
                "reps", str("Répétitions ou durée, ex. 10 par côté"),
                "consigne", str("Consigne")), "title");

        return object(null, props(
                "name", str("Nom du programme"),
                "description", str("Description courte, optionnelle"),
                "warmupDurationMinutes", integer("Durée totale de l'échauffement en minutes (1 à 120), absent = pas d'échauffement"),
                "warmupExercises", array(warmup, "Exercices d'échauffement, dans l'ordre"),
                "blocks", array(block, "Ateliers de la séance (au moins un)")), "name", "blocks");
    }

    // ------------------------------------------------------------------ Exécution

    public Outcome execute(Long coachId, String name, JsonNode args) {
        boolean write = !(name.startsWith("list_") || name.equals("get_player_details"));
        try {
            return switch (name) {
                case "list_players" -> listPlayers(coachId);
                case "get_player_details" -> playerDetails(coachId, args);
                case "list_teams" -> listTeams(coachId);
                case "create_team" -> createTeam(coachId, args);
                case "create_player" -> createPlayer(coachId, args);
                case "set_player_team" -> setPlayerTeam(coachId, args);
                case "add_fiche_test" -> addFicheTest(coachId, args);
                case "list_programs" -> listPrograms(coachId);
                case "create_program" -> createProgram(coachId, args);
                case "assign_program" -> assignProgram(coachId, args);
                default -> new Outcome(error("Outil inconnu : " + name), null, false);
            };
        } catch (IllegalArgumentException | ResourceNotFoundException | ForbiddenOperationException e) {
            String msg = e.getMessage() == null ? "Paramètres invalides." : e.getMessage();
            return new Outcome(error(msg), write ? "Échec : " + msg : null, false);
        } catch (RuntimeException e) {
            log.error("Erreur dans l'outil d'assistant {}", name, e);
            return new Outcome(error("Erreur interne pendant l'exécution de l'outil."), write ? "Échec : erreur interne" : null, false);
        }
    }

    private Outcome listPlayers(Long coachId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PlayerResponse p : playerService.listPlayers(coachId, null)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.id());
            m.put("fullName", p.fullName());
            m.put("poste", p.poste());
            m.put("teamId", p.teamId());
            m.put("teamName", p.teamName());
            m.put("acwrZone", p.acwrZone());
            m.put("acwrRatio", p.acwrRatio());
            m.put("hasActiveAlerts", p.hasActiveAlerts());
            m.put("wellnessSubmittedToday", p.wellnessSubmittedToday());
            m.put("exercisesDoneToday", p.exercisesDone());
            m.put("exercisesTotalToday", p.exercisesTotal());
            rows.add(m);
        }
        return read(Map.of("players", rows));
    }

    private Outcome playerDetails(Long coachId, JsonNode a) {
        long id = reqLong(a, "playerId");
        PlayerResponse p = playerService.getPlayer(coachId, id);
        List<Map<String, Object>> alerts = new ArrayList<>();
        for (PlayerAlert al : alertService.computeAlerts(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", al.type());
            m.put("severity", al.severity());
            m.put("message", al.message());
            alerts.add(m);
        }
        List<Map<String, Object>> fiche = new ArrayList<>();
        for (FicheEntryResponse e : ficheService.listForPlayer(coachId, id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("exerciseName", e.exerciseName());
            m.put("weightKg", e.weight());
            m.put("reps", e.reps());
            m.put("oneRepMaxKg", e.oneRepMax());
            fiche.add(m);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", p.id());
        out.put("fullName", p.fullName());
        out.put("poste", p.poste());
        out.put("teamName", p.teamName());
        out.put("acwrZone", p.acwrZone());
        out.put("acwrRatio", p.acwrRatio());
        out.put("alerts", alerts);
        out.put("fiche", fiche);
        return read(out);
    }

    private Outcome listTeams(Long coachId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TeamResponse t : teamService.list(coachId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.id());
            m.put("name", t.name());
            m.put("playerCount", t.playerCount());
            rows.add(m);
        }
        return read(Map.of("teams", rows));
    }

    private Outcome createTeam(Long coachId, JsonNode a) {
        TeamRequest req = new TeamRequest(reqText(a, "name"), optText(a, "color"));
        validate(req);
        TeamResponse t = teamService.create(coachId, req);
        return write(Map.of("teamId", t.id(), "name", t.name()), "Équipe « " + t.name() + " » créée");
    }

    private Outcome createPlayer(Long coachId, JsonNode a) {
        String password = reqText(a, "password");
        if (password.length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        Long teamId = a.hasNonNull("teamId") ? a.get("teamId").asLong() : null;
        CreatePlayerRequest req = new CreatePlayerRequest(reqText(a, "fullName"), reqText(a, "email"), password, optText(a, "poste"), teamId);
        validate(req);
        PlayerResponse p = playerService.createPlayer(coachId, req);
        return write(Map.of("playerId", p.id(), "fullName", p.fullName()), "Joueur « " + p.fullName() + " » créé");
    }

    private Outcome setPlayerTeam(Long coachId, JsonNode a) {
        long playerId = reqLong(a, "playerId");
        Long teamId = a.hasNonNull("teamId") ? a.get("teamId").asLong() : null;
        PlayerResponse p = playerService.assignTeam(coachId, playerId, teamId);
        String summary = p.teamName() == null
                ? p.fullName() + " retiré de son équipe"
                : p.fullName() + " placé dans « " + p.teamName() + " »";
        return write(Map.of("playerId", p.id(), "teamName", p.teamName() == null ? "" : p.teamName()), summary);
    }

    private Outcome addFicheTest(Long coachId, JsonNode a) {
        long playerId = reqLong(a, "playerId");
        CreateFicheEntryRequest req = new CreateFicheEntryRequest(reqText(a, "exerciseName"), reqDouble(a, "weight"), (int) reqLong(a, "reps"));
        validate(req);
        FicheEntryResponse e = ficheService.addEntry(coachId, playerId, req);
        return write(Map.of("exerciseName", e.exerciseName(), "oneRepMaxKg", e.oneRepMax()),
                "Test « " + e.exerciseName() + " » enregistré (1RM ≈ " + Math.round(e.oneRepMax()) + " kg)");
    }

    private Outcome listPrograms(Long coachId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ProgramResponse p : programService.list(coachId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.id());
            m.put("name", p.name());
            m.put("blocks", p.blocks() == null ? 0 : p.blocks().size());
            m.put("warmupMinutes", p.warmupDurationMinutes());
            rows.add(m);
        }
        return read(Map.of("programs", rows));
    }

    private Outcome createProgram(Long coachId, JsonNode a) {
        CreateProgramRequest req = mapper.convertValue(a, CreateProgramRequest.class);
        validate(req);
        ProgramResponse p = programService.create(coachId, req);
        return write(Map.of("programId", p.id(), "name", p.name()), "Programme « " + p.name() + " » créé");
    }

    private Outcome assignProgram(Long coachId, JsonNode a) {
        long programId = reqLong(a, "programId");
        Set<Long> ids = new LinkedHashSet<>();
        if (a.path("playerIds").isArray()) {
            for (JsonNode n : a.get("playerIds")) {
                if (n.isNumber()) ids.add(n.asLong());
            }
        }
        if (a.hasNonNull("teamId")) {
            for (PlayerResponse p : playerService.listPlayers(coachId, a.get("teamId").asLong())) {
                ids.add(p.id());
            }
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Aucun joueur ciblé : donne playerIds ou une équipe qui contient des joueurs.");
        }
        String programName = programService.list(coachId).stream()
                .filter(p -> p.id().equals(programId)).map(ProgramResponse::name).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Programme introuvable : " + programId));
        AssignProgramResponse r = programService.assign(coachId, programId, new AssignProgramRequest(new ArrayList<>(ids)));
        return write(Map.of("playersCount", r.playersCount(), "exercisesPerPlayer", r.exercisesCreatedPerPlayer()),
                "Programme « " + programName + " » assigné à " + r.playersCount() + " joueur" + (r.playersCount() > 1 ? "s" : ""));
    }

    // ------------------------------------------------------------------ Utilitaires

    private <T> void validate(T target) {
        Set<ConstraintViolation<T>> violations = validator.validate(target);
        if (!violations.isEmpty()) {
            String msg = violations.stream().limit(5)
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .collect(Collectors.joining(" ; "));
            throw new IllegalArgumentException("Données invalides — " + msg);
        }
    }

    private Outcome read(Object data) {
        return new Outcome(mapper.valueToTree(data), null, true);
    }

    private Outcome write(Object data, String summary) {
        return new Outcome(mapper.valueToTree(data), summary, true);
    }

    private JsonNode error(String message) {
        ObjectNode n = mapper.createObjectNode();
        n.put("error", message);
        return n;
    }

    private long reqLong(JsonNode a, String field) {
        JsonNode n = a.path(field);
        if (!n.isNumber()) throw new IllegalArgumentException("Paramètre manquant ou invalide : " + field);
        return n.asLong();
    }

    private double reqDouble(JsonNode a, String field) {
        JsonNode n = a.path(field);
        if (!n.isNumber()) throw new IllegalArgumentException("Paramètre manquant ou invalide : " + field);
        return n.asDouble();
    }

    private String reqText(JsonNode a, String field) {
        String v = optText(a, field);
        if (v == null) throw new IllegalArgumentException("Paramètre manquant : " + field);
        return v;
    }

    private String optText(JsonNode a, String field) {
        JsonNode n = a.path(field);
        if (n.isMissingNode() || n.isNull()) return null;
        String v = n.asText().trim();
        return v.isEmpty() ? null : v;
    }

    // ------------------------------------------------------------------ Constructeurs de schéma

    private ObjectNode fn(String name, String description, ObjectNode parameters) {
        ObjectNode n = mapper.createObjectNode();
        n.put("name", name);
        n.put("description", description);
        if (parameters != null) n.set("parameters", parameters);
        return n;
    }

    private ObjectNode props(Object... keyValues) {
        ObjectNode n = mapper.createObjectNode();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            n.set((String) keyValues[i], (ObjectNode) keyValues[i + 1]);
        }
        return n;
    }

    private ObjectNode object(String description, ObjectNode properties, String... required) {
        ObjectNode n = mapper.createObjectNode();
        n.put("type", "OBJECT");
        if (description != null) n.put("description", description);
        n.set("properties", properties);
        if (required.length > 0) {
            ArrayNode r = n.putArray("required");
            for (String s : required) r.add(s);
        }
        return n;
    }

    private ObjectNode array(ObjectNode items, String description) {
        ObjectNode n = mapper.createObjectNode();
        n.put("type", "ARRAY");
        n.put("description", description);
        n.set("items", items);
        return n;
    }

    private ObjectNode typed(String type, String description) {
        ObjectNode n = mapper.createObjectNode();
        n.put("type", type);
        n.put("description", description);
        return n;
    }

    private ObjectNode str(String d) { return typed("STRING", d); }

    private ObjectNode integer(String d) { return typed("INTEGER", d); }

    private ObjectNode number(String d) { return typed("NUMBER", d); }

    private ObjectNode strEnum(String d, String... values) {
        ObjectNode n = typed("STRING", d);
        ArrayNode e = n.putArray("enum");
        for (String v : values) e.add(v);
        return n;
    }
}
