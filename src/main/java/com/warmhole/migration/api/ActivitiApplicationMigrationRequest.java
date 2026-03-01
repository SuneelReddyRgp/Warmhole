package com.warmhole.migration.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ActivitiApplicationMigrationRequest(
    @NotEmpty(message = "pegaRuleXmls is required")
    List<@NotBlank(message = "Each pega rule xml must be non-empty") String> pegaRuleXmls,
    String packageName
) {
}
