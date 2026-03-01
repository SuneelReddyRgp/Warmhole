package com.warmhole.migration.api;

import jakarta.validation.constraints.NotBlank;

public record RuleMigrationRequest(
    @NotBlank(message = "pegaRuleXml is required")
    String pegaRuleXml,
    String processKey,
    String ruleName,
    String packageName,
    String targetEngine
) {
}
