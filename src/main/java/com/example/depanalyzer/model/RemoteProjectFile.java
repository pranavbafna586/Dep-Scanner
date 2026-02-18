package com.example.depanalyzer.model;

public class RemoteProjectFile {
    private ProjectType projectType;
    private String fileName;
    private String content;

    public RemoteProjectFile(ProjectType projectType, String fileName, String content) {
        this.projectType = projectType;
        this.fileName = fileName;
        this.content = content;
    }

    public ProjectType getProjectType() {
        return projectType;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContent() {
        return content;
    }
}
