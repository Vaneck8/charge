package com.charge.backend.assistant;

import com.charge.backend.exception.AssistantException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Appel REST à l'API Gemini (palier gratuit de Google AI Studio). La clé reste côté serveur. */
@Slf4j
@Component
public class GeminiClient {

    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${app.gemini.api-key:}")
    private String apiKey;

    @Value("${app.gemini.model:gemini-2.5-flash}")
    private String model;

    public GeminiClient(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String model() {
        return model;
    }

    public JsonNode generate(ObjectNode body) {
        if (!isConfigured()) {
            throw new AssistantException(HttpStatus.SERVICE_UNAVAILABLE,
                    "L'assistant n'est pas configuré : ajoute la clé Gemini (APP_GEMINI_API_KEY) sur le serveur.");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            if (code >= 200 && code < 300) {
                return mapper.readTree(response.body());
            }
            log.warn("Gemini a répondu HTTP {}", code);
            if (code == 429) {
                throw new AssistantException(HttpStatus.TOO_MANY_REQUESTS,
                        "L'assistant est très sollicité (quota gratuit atteint). Réessaie dans une minute.");
            }
            if (code == 400 || code == 401 || code == 403) {
                throw new AssistantException(HttpStatus.SERVICE_UNAVAILABLE,
                        "La clé Gemini est refusée ou invalide. Vérifie APP_GEMINI_API_KEY sur le serveur.");
            }
            if (code == 404) {
                throw new AssistantException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Le modèle Gemini « " + model + " » est introuvable. Vérifie APP_GEMINI_MODEL.");
            }
            throw new AssistantException(HttpStatus.BAD_GATEWAY, "Gemini est momentanément indisponible. Réessaie dans un instant.");
        } catch (AssistantException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssistantException(HttpStatus.BAD_GATEWAY, "La requête vers Gemini a été interrompue.");
        } catch (IOException e) {
            log.warn("Échec de l'appel Gemini : {}", e.getClass().getSimpleName());
            throw new AssistantException(HttpStatus.BAD_GATEWAY, "Impossible de joindre Gemini pour le moment.");
        }
    }
}
