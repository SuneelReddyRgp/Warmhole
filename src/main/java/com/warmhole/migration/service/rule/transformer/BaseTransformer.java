package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;

import java.util.List;
import java.util.Locale;

abstract class BaseTransformer {

    protected MigrationArtifact javaArtifact(ParsedRule rule, String suffix, String content) {
        String className = toClassName(rule.ruleName()) + suffix;
        return new MigrationArtifact(className + ".java", "text/x-java", content);
    }

    protected MigrationArtifact xmlArtifact(String name, String content) {
        return new MigrationArtifact(name, "application/xml", content);
    }

    protected MigrationArtifact jsonArtifact(String name, String content) {
        return new MigrationArtifact(name, "application/json", content);
    }

    protected List<MigrationWarning> manualReviewWarning(String message) {
        return List.of(new MigrationWarning(WarningSeverity.WARNING, "MANUAL_REVIEW", message));
    }

    protected String toClassName(String value) {
        if (value == null || value.isBlank()) {
            return "GeneratedRule";
        }

        String[] parts = value.replaceAll("[^a-zA-Z0-9]+", " ").trim().split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (!part.isBlank()) {
                builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
                if (part.length() > 1) {
                    builder.append(part.substring(1));
                }
            }
        }

        if (builder.isEmpty()) {
            return "GeneratedRule";
        }

        if (Character.isDigit(builder.charAt(0))) {
            builder.insert(0, "R");
        }

        return builder.toString();
    }

    protected String toConstant(String value) {
        if (value == null || value.isBlank()) {
            return "UNKNOWN";
        }

        String constant = value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        return constant.isBlank() ? "UNKNOWN" : constant;
    }

    protected String defaultPackage(String packageName) {
        if (packageName == null || packageName.isBlank()) {
            return "com.warmhole.generated";
        }
        return packageName;
    }
}
