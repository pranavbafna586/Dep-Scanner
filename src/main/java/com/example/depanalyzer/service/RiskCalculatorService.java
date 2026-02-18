package com.example.depanalyzer.service;

import com.example.depanalyzer.model.UpgradeRisk;
import org.springframework.stereotype.Service;

@Service
public class RiskCalculatorService {

    public UpgradeRisk calculateRisk(String currentVersion, String latestStableVersion, boolean currentHasCve) {
        if (currentHasCve) {
            return UpgradeRisk.HIGH;
        }
        if (latestStableVersion == null || latestStableVersion.isBlank()) {
            return UpgradeRisk.HIGH;
        }

        int[] current = extractVersionParts(currentVersion);
        int[] latest = extractVersionParts(latestStableVersion);
        if (current == null || latest == null) {
            return UpgradeRisk.HIGH;
        }

        if (current[0] != latest[0]) {
            return UpgradeRisk.HIGH;
        }
        if (current[1] != latest[1]) {
            return UpgradeRisk.MEDIUM;
        }
        return UpgradeRisk.LOW;
    }

    private int[] extractVersionParts(String version) {
        if (version == null || version.isBlank() || "UNKNOWN".equalsIgnoreCase(version)) {
            return null;
        }

        String[] pieces = version.split("[^0-9]+");
        int[] parts = new int[]{0, 0, 0};
        int count = 0;
        for (String piece : pieces) {
            if (piece == null || piece.isBlank()) {
                continue;
            }
            if (count >= 3) {
                break;
            }
            try {
                parts[count++] = Integer.parseInt(piece);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        if (count == 0) {
            return null;
        }
        return parts;
    }
}
