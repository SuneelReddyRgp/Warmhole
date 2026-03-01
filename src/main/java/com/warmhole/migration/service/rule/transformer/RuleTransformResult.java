package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.RuleType;

import java.util.List;

public record RuleTransformResult(
    RuleType ruleType,
    List<MigrationArtifact> artifacts,
    List<MigrationWarning> warnings
) {
}
