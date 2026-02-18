package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.exception.UnsupportedProjectTypeException;
import com.example.depanalyzer.model.DetectedProject;
import com.example.depanalyzer.model.ProjectType;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ProjectDetectorService {

    public DetectedProject detectFromPath(String projectPath) {
        if (projectPath == null || projectPath.isBlank()) {
            throw new AnalysisException("projectPath is required");
        }

        Path root = Path.of(projectPath);
        if (!Files.exists(root) || !Files.isDirectory(root)) {
            throw new AnalysisException("Invalid project path: " + projectPath);
        }

        Path pom = root.resolve("pom.xml");
        Path gradle = root.resolve("build.gradle");
        Path gradleKts = root.resolve("build.gradle.kts");

        if (Files.exists(pom)) {
            return new DetectedProject(ProjectType.MAVEN, pom);
        }
        if (Files.exists(gradle)) {
            return new DetectedProject(ProjectType.GRADLE, gradle);
        }
        if (Files.exists(gradleKts)) {
            return new DetectedProject(ProjectType.GRADLE, gradleKts);
        }

        throw new UnsupportedProjectTypeException(
                "Unsupported project type. Expected pom.xml, build.gradle, or build.gradle.kts"
        );
    }

    public ProjectType detectFromFileName(String fileName) {
        if (fileName == null) {
            throw new UnsupportedProjectTypeException("Uploaded file name is missing");
        }
        String normalized;
        try {
            normalized = Path.of(fileName).getFileName().toString();
        } catch (Exception ex) {
            throw new UnsupportedProjectTypeException("Invalid uploaded file name");
        }
        if ("pom.xml".equalsIgnoreCase(normalized)) {
            return ProjectType.MAVEN;
        }
        if ("build.gradle".equalsIgnoreCase(normalized) || "build.gradle.kts".equalsIgnoreCase(normalized)) {
            return ProjectType.GRADLE;
        }
        throw new UnsupportedProjectTypeException("Invalid file. Upload pom.xml, build.gradle, or build.gradle.kts");
    }
}
