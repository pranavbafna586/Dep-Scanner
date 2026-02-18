package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.model.Dependency;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GradleParserService {
    private static final Pattern DEPENDENCY_PATTERN = Pattern.compile(
            "(?m)^\\s*(?:implementation|api|compileOnly|runtimeOnly|testImplementation|testCompileOnly|testRuntimeOnly|annotationProcessor)\\s*(?:\\(\\s*)?[\"']([^:\"'\\s]+):([^:\"'\\s]+):([^\"'\\)\\s]+)[\"']\\s*\\)?"
    );

    public List<Dependency> parse(Path gradleFilePath) {
        try {
            return parse(Files.readString(gradleFilePath, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new AnalysisException("Failed to parse Gradle file: " + ex.getMessage(), ex);
        }
    }

    public List<Dependency> parse(String gradleContent) {
        try {
            Map<String, Dependency> unique = new LinkedHashMap<>();
            Matcher matcher = DEPENDENCY_PATTERN.matcher(gradleContent);
            while (matcher.find()) {
                String groupId = matcher.group(1).trim();
                String artifactId = matcher.group(2).trim();
                String version = matcher.group(3).trim();

                Dependency dependency = new Dependency(groupId, artifactId, version);
                unique.put(groupId + ":" + artifactId + ":" + version, dependency);
            }
            return new ArrayList<>(unique.values());
        } catch (Exception ex) {
            throw new AnalysisException("Failed to parse Gradle dependencies: " + ex.getMessage(), ex);
        }
    }
}
