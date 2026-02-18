package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.exception.UnsupportedProjectTypeException;
import com.example.depanalyzer.model.ProjectType;
import com.example.depanalyzer.model.RemoteProjectFile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Service
public class GitHubProjectService {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RetryExecutor retryExecutor;

    public GitHubProjectService(RestTemplate restTemplate, ObjectMapper objectMapper, RetryExecutor retryExecutor) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.retryExecutor = retryExecutor;
    }

    public RemoteProjectFile fetchBuildFile(String repoUrl) {
        if (repoUrl == null || repoUrl.isBlank()) {
            throw new AnalysisException("repoUrl is required");
        }
        String[] ownerRepo = extractOwnerRepo(repoUrl);
        String owner = ownerRepo[0];
        String repo = ownerRepo[1];

        return retryExecutor.execute("GitHub repository fetch", () -> {
            String contentsUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/contents";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Accept", "application/vnd.github+json");
            headers.set("User-Agent", "dependency-analyzer-tool");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> contentsResponse = restTemplate.exchange(contentsUrl, HttpMethod.GET, entity, String.class);
            String body = contentsResponse.getBody();
            if (body == null || body.isBlank()) {
                throw new AnalysisException("Unable to read repository contents");
            }

            JsonNode files = objectMapper.readTree(body);
            if (!files.isArray()) {
                throw new AnalysisException("Unexpected GitHub contents response");
            }

            JsonNode selected = selectBuildFile(files);
            String fileName = selected.path("name").asText();
            String downloadUrl = selected.path("download_url").asText();
            if (downloadUrl == null || downloadUrl.isBlank()) {
                throw new AnalysisException("Build file download URL not found in repository");
            }

            ResponseEntity<String> fileResponse = restTemplate.exchange(downloadUrl, HttpMethod.GET, entity, String.class);
            String content = fileResponse.getBody();
            if (content == null || content.isBlank()) {
                throw new AnalysisException("Build file content is empty");
            }

            ProjectType projectType = "pom.xml".equalsIgnoreCase(fileName) ? ProjectType.MAVEN : ProjectType.GRADLE;
            return new RemoteProjectFile(projectType, fileName, content);
        });
    }

    private String[] extractOwnerRepo(String repoUrl) {
        try {
            URI uri = URI.create(repoUrl);
            if (!"github.com".equalsIgnoreCase(uri.getHost())) {
                throw new AnalysisException("repoUrl must be a public GitHub URL");
            }
            String[] segments = uri.getPath().split("/");
            List<String> filtered = new ArrayList<>();
            for (String segment : segments) {
                if (!segment.isBlank()) {
                    filtered.add(segment);
                }
            }
            if (filtered.size() < 2) {
                throw new AnalysisException("Invalid GitHub repository URL");
            }
            String owner = filtered.get(0);
            String repo = filtered.get(1).replaceAll("\\.git$", "");
            return new String[]{owner, repo};
        } catch (IllegalArgumentException ex) {
            throw new AnalysisException("Invalid repoUrl format", ex);
        }
    }

    private JsonNode selectBuildFile(JsonNode files) {
        JsonNode pom = null;
        JsonNode gradle = null;
        JsonNode gradleKts = null;

        for (JsonNode file : files) {
            String name = file.path("name").asText();
            if ("pom.xml".equalsIgnoreCase(name)) {
                pom = file;
            } else if ("build.gradle".equalsIgnoreCase(name)) {
                gradle = file;
            } else if ("build.gradle.kts".equalsIgnoreCase(name)) {
                gradleKts = file;
            }
        }

        if (pom != null) {
            return pom;
        }
        if (gradle != null) {
            return gradle;
        }
        if (gradleKts != null) {
            return gradleKts;
        }

        throw new UnsupportedProjectTypeException(
                "Unsupported project type in repository root. Expected pom.xml, build.gradle, or build.gradle.kts"
        );
    }
}
