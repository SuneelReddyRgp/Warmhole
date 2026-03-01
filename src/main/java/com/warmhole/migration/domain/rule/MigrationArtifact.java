package com.warmhole.migration.domain.rule;

public record MigrationArtifact(
    String fileName,
    String contentType,
    String content
) {
}
