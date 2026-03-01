package com.warmhole.migration.api;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.RuleType;

import java.util.List;
import java.util.Map;

public record RuleMigrationResponse(
    RuleType ruleType,
    String ruleName,
    String processKey,
    String targetEngine,
    List<MigrationArtifact> artifacts,
    List<MigrationWarning> warnings,
    Map<String, String> sourceAttributes
) {
}
