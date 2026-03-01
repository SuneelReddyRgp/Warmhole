package com.warmhole.migration.api;

import jakarta.validation.constraints.NotBlank;

public record FlowMigrationRequest(
    @NotBlank(message = "pegaFlowXml is required")
    String pegaFlowXml,
    String processKey,
    String processName,
    String targetEngine
) {
}