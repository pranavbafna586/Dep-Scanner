package com.example.depanalyzer.model;

import java.util.ArrayList;
import java.util.List;

public class EnrichedDependency extends Dependency {
    private List<String> latestVersions = new ArrayList<>();
    private String latestStableVersion;
    private String mavenCentralLink;
    private UpgradeRisk upgradeRisk;
    private boolean hasCVE;

    public EnrichedDependency() {
    }

    public EnrichedDependency(String groupId, String artifactId, String currentVersion) {
        super(groupId, artifactId, currentVersion);
    }

    public List<String> getLatestVersions() {
        return latestVersions;
    }

    public void setLatestVersions(List<String> latestVersions) {
        this.latestVersions = latestVersions;
    }

    public String getLatestStableVersion() {
        return latestStableVersion;
    }

    public void setLatestStableVersion(String latestStableVersion) {
        this.latestStableVersion = latestStableVersion;
    }

    public String getMavenCentralLink() {
        return mavenCentralLink;
    }

    public void setMavenCentralLink(String mavenCentralLink) {
        this.mavenCentralLink = mavenCentralLink;
    }

    public UpgradeRisk getUpgradeRisk() {
        return upgradeRisk;
    }

    public void setUpgradeRisk(UpgradeRisk upgradeRisk) {
        this.upgradeRisk = upgradeRisk;
    }

    public boolean isHasCVE() {
        return hasCVE;
    }

    public void setHasCVE(boolean hasCVE) {
        this.hasCVE = hasCVE;
    }
}
