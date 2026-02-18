package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.model.AnalysisResponse;
import com.example.depanalyzer.model.EnrichedDependency;
import com.example.depanalyzer.model.UpgradeRisk;
import org.apache.poi.common.usermodel.HyperlinkType;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class ExcelReportService {

    public byte[] generateReport(AnalysisResponse analysisResponse) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Dependency Analysis");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle lowStyle = createRiskStyle(workbook, IndexedColors.LIGHT_GREEN);
            CellStyle mediumStyle = createRiskStyle(workbook, IndexedColors.LIGHT_YELLOW);
            CellStyle highStyle = createRiskStyle(workbook, IndexedColors.ROSE);
            CellStyle lowLinkStyle = createLinkStyle(workbook, lowStyle);
            CellStyle mediumLinkStyle = createLinkStyle(workbook, mediumStyle);
            CellStyle highLinkStyle = createLinkStyle(workbook, highStyle);

            String[] headers = {
                    "Group ID",
                    "Artifact ID",
                    "Current Version",
                    "Latest Stable Version",
                    "Maven Central Link",
                    "Upgrade Risk"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            List<EnrichedDependency> dependencies = analysisResponse.getDependencies();
            int rowIndex = 1;
            for (EnrichedDependency dependency : dependencies) {
                Row row = sheet.createRow(rowIndex++);
                UpgradeRisk risk = dependency.getUpgradeRisk() == null
                        ? UpgradeRisk.HIGH
                        : dependency.getUpgradeRisk();
                CellStyle rowStyle = switch (risk) {
                    case HIGH -> highStyle;
                    case MEDIUM -> mediumStyle;
                    case LOW -> lowStyle;
                    default -> mediumStyle;
                };
                CellStyle linkStyle = switch (risk) {
                    case HIGH -> highLinkStyle;
                    case MEDIUM -> mediumLinkStyle;
                    case LOW -> lowLinkStyle;
                    default -> mediumLinkStyle;
                };

                createTextCell(row, 0, dependency.getGroupId(), rowStyle);
                createTextCell(row, 1, dependency.getArtifactId(), rowStyle);
                createTextCell(row, 2, dependency.getCurrentVersion(), rowStyle);
                createTextCell(row, 3, defaultValue(dependency.getLatestStableVersion(), "NO_SAFE_VERSION_FOUND"), rowStyle);

                Cell linkCell = row.createCell(4);
                String link = dependency.getMavenCentralLink();
                linkCell.setCellValue(defaultValue(link, ""));
                if (link != null && !link.isBlank()) {
                    linkCell.setHyperlink(workbook.getCreationHelper().createHyperlink(HyperlinkType.URL));
                    linkCell.getHyperlink().setAddress(link);
                }
                linkCell.setCellStyle(linkStyle);

                String riskLabel = dependency.getUpgradeRisk() == null
                        ? UpgradeRisk.HIGH.name()
                        : dependency.getUpgradeRisk().name();
                if (dependency.isHasCVE()) {
                    riskLabel += " (CURRENT VERSION HAS CVE)";
                }
                createTextCell(row, 5, riskLabel, rowStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new AnalysisException("Failed to generate Excel report: " + ex.getMessage(), ex);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createRiskStyle(Workbook workbook, IndexedColors background) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(background.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createLinkStyle(Workbook workbook, CellStyle baseStyle) {
        CellStyle style = workbook.createCellStyle();
        style.cloneStyleFrom(baseStyle);
        Font linkFont = workbook.createFont();
        linkFont.setUnderline(Font.U_SINGLE);
        linkFont.setColor(IndexedColors.BLUE.getIndex());
        style.setFont(linkFont);
        return style;
    }

    private void createTextCell(Row row, int index, String value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(defaultValue(value, ""));
        cell.setCellStyle(style);
    }

    private String defaultValue(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
