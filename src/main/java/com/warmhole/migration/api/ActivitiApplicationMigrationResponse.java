package com.warmhole.migration.api;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.rule.MigrationArtifact;

import java.util.List;

public record ActivitiApplicationMigrationResponse(
    String targetEngine,
    int totalRules,
    List<RuleMigrationResponse> ruleResults,
    List<MigrationArtifact> artifacts,
    List<MigrationWarning> warnings
) {
}
