# Dependency Analyzer & Upgrade Advisor

Spring Boot REST API that analyzes Java dependencies from Maven/Gradle projects and returns a styled Excel report with:

- current dependency versions
- latest 3 versions from Maven Central
- OSV vulnerability checks
- latest stable version (no CVEs among latest 3)
- upgrade risk (Low/Medium/High)

## Endpoints

- `POST /api/analyze/path`
  - JSON body: `{ "projectPath": "C:/path/to/project" }`
- `POST /api/analyze/upload`
  - multipart form field: `file` (`pom.xml`, `build.gradle`, or `build.gradle.kts`)
- `POST /api/analyze/github`
  - JSON body: `{ "repoUrl": "https://github.com/owner/repo" }`

All endpoints return `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`.

## Run

```bash
mvn spring-boot:run
```

## Build

```bash
mvn -DskipTests package
```
