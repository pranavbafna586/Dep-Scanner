package com.example.depanalyzer.model;

import java.util.ArrayList;
import java.util.List;

public class AnalysisResponse {
    private List<EnrichedDependency> dependencies = new ArrayList<>();
    private ProjectType projectType;
    private int totalDependencies;
    private int highRiskCount;

    public List<EnrichedDependency> getDependencies() {
        return dependencies;
    }

    public void setDependencies(List<EnrichedDependency> dependencies) {
        this.dependencies = dependencies;
    }

    public ProjectType getProjectType() {
        return projectType;
    }

    public void setProjectType(ProjectType projectType) {
        this.projectType = projectType;
    }

    public int getTotalDependencies() {
        return totalDependencies;
    }

    public void setTotalDependencies(int totalDependencies) {
        this.totalDependencies = totalDependencies;
    }

    public int getHighRiskCount() {
        return highRiskCount;
    }

    public void setHighRiskCount(int highRiskCount) {
        this.highRiskCount = highRiskCount;
    }
}
