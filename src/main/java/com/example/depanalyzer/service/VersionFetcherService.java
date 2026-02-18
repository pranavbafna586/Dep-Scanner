package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.ExternalServiceException;
import com.example.depanalyzer.model.Dependency;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.maven.artifact.versioning.ComparableVersion;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class VersionFetcherService {
    private static final String MAVEN_SEARCH_URL = "https://search.maven.org/solrsearch/select";
    private final Map<String, List<String>> versionCache = new ConcurrentHashMap<>();

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RetryExecutor retryExecutor;

    public VersionFetcherService(RestTemplate restTemplate, ObjectMapper objectMapper, RetryExecutor retryExecutor) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.retryExecutor = retryExecutor;
    }

    public List<String> fetchLatestThreeVersions(Dependency dependency) {
        String key = dependency.getGroupId() + ":" + dependency.getArtifactId();
        if (versionCache.containsKey(key)) {
            return versionCache.get(key);
        }
        if (!isValidCoordinate(dependency.getGroupId(), dependency.getArtifactId())) {
            return List.of();
        }

        try {
            return retryExecutor.execute("Maven Central lookup", () -> {
                String query = "g:" + dependency.getGroupId() + " AND a:" + dependency.getArtifactId();
                URI uri = UriComponentsBuilder.fromHttpUrl(MAVEN_SEARCH_URL)
                        .queryParam("q", query)
                        .queryParam("core", "gav")
                        .queryParam("rows", 10)
                        .queryParam("wt", "json")
                        .build()
                        .encode()
                        .toUri();

                String response = restTemplate.getForObject(uri, String.class);
                if (response == null || response.isBlank()) {
                    return List.of();
                }

                JsonNode root = objectMapper.readTree(response);
                JsonNode docs = root.path("response").path("docs");
                if (!docs.isArray() || docs.isEmpty()) {
                    return List.of();
                }

                List<String> versions = new ArrayList<>();
                for (JsonNode doc : docs) {
                    String version = doc.path("v").asText(null);
                    if (version != null && !version.isBlank()) {
                        versions.add(version.trim());
                    }
                }

                versions = versions.stream()
                        .distinct()
                        .sorted(Comparator.comparing(ComparableVersion::new).reversed())
                        .limit(3)
                        .toList();
                versionCache.put(key, versions);
                return versions;
            });
        } catch (ExternalServiceException ex) {
            return List.of();
        }
    }

    public String buildMavenCentralLink(String groupId, String artifactId) {
        return "https://search.maven.org/artifact/" + groupId + "/" + artifactId + "/jar";
    }

    private boolean isValidCoordinate(String groupId, String artifactId) {
        return isSimpleToken(groupId) && isSimpleToken(artifactId);
    }

    private boolean isSimpleToken(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return !value.contains("${")
                && !value.contains("}")
                && !value.contains(" ")
                && !value.contains("/");
    }
}
