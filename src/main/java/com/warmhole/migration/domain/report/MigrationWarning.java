package com.warmhole.migration.domain.report;

public record MigrationWarning(
    WarningSeverity severity,
    String code,
    String message
) {
}