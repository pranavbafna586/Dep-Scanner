package com.example.depanalyzer.controller;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.model.AnalysisRequest;
import com.example.depanalyzer.model.AnalysisResponse;
import com.example.depanalyzer.service.AnalysisService;
import com.example.depanalyzer.service.ExcelReportService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/analyze")
public class AnalysisController {
    private static final String XLSX_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final AnalysisService analysisService;
    private final ExcelReportService excelReportService;

    public AnalysisController(AnalysisService analysisService, ExcelReportService excelReportService) {
        this.analysisService = analysisService;
        this.excelReportService = excelReportService;
    }

    @PostMapping(
            value = "/path",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = XLSX_MEDIA_TYPE
    )
    public ResponseEntity<byte[]> analyzeByPath(@Valid @RequestBody AnalysisRequest request) {
        if (request.getProjectPath() == null || request.getProjectPath().isBlank()) {
            throw new AnalysisException("projectPath is required");
        }
        AnalysisResponse response = analysisService.analyzeLocalPath(request.getProjectPath());
        return buildExcelResponse(response);
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = XLSX_MEDIA_TYPE
    )
    public ResponseEntity<byte[]> analyzeByUpload(@RequestPart("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AnalysisException("Build file upload is required");
        }
        String fileName = file.getOriginalFilename();
        try {
            AnalysisResponse response = analysisService.analyzeUploadedBuildFile(fileName, file.getBytes());
            return buildExcelResponse(response);
        } catch (IOException ex) {
            throw new AnalysisException("Unable to read uploaded file", ex);
        }
    }

    @PostMapping(
            value = "/github",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = XLSX_MEDIA_TYPE
    )
    public ResponseEntity<byte[]> analyzeByGithub(@Valid @RequestBody AnalysisRequest request) {
        if (request.getRepoUrl() == null || request.getRepoUrl().isBlank()) {
            throw new AnalysisException("repoUrl is required");
        }
        AnalysisResponse response = analysisService.analyzeGitHubRepo(request.getRepoUrl());
        return buildExcelResponse(response);
    }

    private ResponseEntity<byte[]> buildExcelResponse(AnalysisResponse response) {
        byte[] excel = excelReportService.generateReport(response);
        String fileName = "dependency-analysis-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                + ".xlsx";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(fileName).build()
        );
        headers.setContentLength(excel.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(excel);
    }
}
