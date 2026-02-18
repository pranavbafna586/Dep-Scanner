package com.example.depanalyzer.service;

import com.example.depanalyzer.model.AnalysisResponse;
import com.example.depanalyzer.model.Dependency;
import com.example.depanalyzer.model.DetectedProject;
import com.example.depanalyzer.model.EnrichedDependency;
import com.example.depanalyzer.model.ProjectType;
import com.example.depanalyzer.model.UpgradeRisk;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisService {
    private final ProjectDetectorService projectDetectorService;
    private final MavenParserService mavenParserService;
    private final GradleParserService gradleParserService;
    private final VersionFetcherService versionFetcherService;
    private final VulnerabilityService vulnerabilityService;
    private final RiskCalculatorService riskCalculatorService;
    private final GitHubProjectService gitHubProjectService;

    public AnalysisService(
            ProjectDetectorService projectDetectorService,
            MavenParserService mavenParserService,
            GradleParserService gradleParserService,
            VersionFetcherService versionFetcherService,
            VulnerabilityService vulnerabilityService,
            RiskCalculatorService riskCalculatorService,
            GitHubProjectService gitHubProjectService
    ) {
        this.projectDetectorService = projectDetectorService;
        this.mavenParserService = mavenParserService;
        this.gradleParserService = gradleParserService;
        this.versionFetcherService = versionFetcherService;
        this.vulnerabilityService = vulnerabilityService;
        this.riskCalculatorService = riskCalculatorService;
        this.gitHubProjectService = gitHubProjectService;
    }

    public AnalysisResponse analyzeLocalPath(String projectPath) {
        DetectedProject detected = projectDetectorService.detectFromPath(projectPath);
        List<Dependency> dependencies = detected.getProjectType() == ProjectType.MAVEN
                ? mavenParserService.parse(detected.getBuildFilePath())
                : gradleParserService.parse(detected.getBuildFilePath());
        return enrichDependencies(detected.getProjectType(), dependencies);
    }

    public AnalysisResponse analyzeUploadedBuildFile(String fileName, byte[] content) {
        ProjectType projectType = projectDetectorService.detectFromFileName(fileName);
        List<Dependency> dependencies = projectType == ProjectType.MAVEN
                ? mavenParserService.parse(content)
                : gradleParserService.parse(new String(content, StandardCharsets.UTF_8));
        return enrichDependencies(projectType, dependencies);
    }

    public AnalysisResponse analyzeGitHubRepo(String repoUrl) {
        var remoteFile = gitHubProjectService.fetchBuildFile(repoUrl);
        List<Dependency> dependencies = remoteFile.getProjectType() == ProjectType.MAVEN
                ? mavenParserService.parse(remoteFile.getContent())
                : gradleParserService.parse(remoteFile.getContent());
        return enrichDependencies(remoteFile.getProjectType(), dependencies);
    }

    private AnalysisResponse enrichDependencies(ProjectType projectType, List<Dependency> dependencies) {
        List<EnrichedDependency> enriched = new ArrayList<>();
        int highRiskCount = 0;

        for (Dependency dependency : dependencies) {
            EnrichedDependency item = new EnrichedDependency(
                    dependency.getGroupId(),
                    dependency.getArtifactId(),
                    dependency.getCurrentVersion()
            );
            item.setMavenCentralLink(
                    versionFetcherService.buildMavenCentralLink(dependency.getGroupId(), dependency.getArtifactId())
            );

            List<String> latestVersions = versionFetcherService.fetchLatestThreeVersions(dependency);
            item.setLatestVersions(latestVersions);

            String latestStableVersion = vulnerabilityService.findLatestStableVersion(dependency, latestVersions);
            item.setLatestStableVersion(latestStableVersion);

            boolean currentHasCve = vulnerabilityService.hasKnownVulnerability(
                    dependency.getArtifactId(),
                    dependency.getCurrentVersion()
            );
            item.setHasCVE(currentHasCve);

            UpgradeRisk risk = riskCalculatorService.calculateRisk(
                    dependency.getCurrentVersion(),
                    latestStableVersion,
                    currentHasCve
            );
            item.setUpgradeRisk(risk);

            if (risk == UpgradeRisk.HIGH) {
                highRiskCount++;
            }
            enriched.add(item);
        }

        AnalysisResponse response = new AnalysisResponse();
        response.setProjectType(projectType);
        response.setDependencies(enriched);
        response.setTotalDependencies(enriched.size());
        response.setHighRiskCount(highRiskCount);
        return response;
    }
}
