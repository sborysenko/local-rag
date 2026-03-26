package com.itera.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itera.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class OllamaModelService {

    private static final Logger log = LoggerFactory.getLogger(OllamaModelService.class);

    private final String ollamaBaseUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OllamaModelService(AppProperties props, ObjectMapper objectMapper) {
        this.ollamaBaseUrl = props.ollamaBaseUrl();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public List<String> listModels() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ollamaBaseUrl + "/api/tags"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());
            List<String> models = new ArrayList<>();
            root.path("models").forEach(m -> models.add(m.path("name").asText()));
            return models;
        } catch (Exception e) {
            log.debug("Ollama not available: {}", e.getMessage());
            return List.of();
        }
    }
}
