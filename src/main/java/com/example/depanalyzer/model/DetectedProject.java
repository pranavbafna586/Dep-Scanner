package com.example.depanalyzer.model;

import java.nio.file.Path;

public class DetectedProject {
    private ProjectType projectType;
    private Path buildFilePath;

    public DetectedProject(ProjectType projectType, Path buildFilePath) {
        this.projectType = projectType;
        this.buildFilePath = buildFilePath;
    }

    public ProjectType getProjectType() {
        return projectType;
    }

    public Path getBuildFilePath() {
        return buildFilePath;
    }
}
