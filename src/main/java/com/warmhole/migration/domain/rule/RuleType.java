package com.warmhole.migration.domain.rule;

import java.util.Locale;

public enum RuleType {
    CASE_TYPE,
    FLOW,
    FLOW_ACTION,
    ACTIVITY,
    DATA_TRANSFORM,
    SERVICE_REST,
    DECLARE_TRIGGER,
    DECISION_TABLE,
    DECISION_TREE,
    WHEN_RULE,
    DECLARE_EXPRESSION,
    CORRESPONDENCE,
    SECTION,
    REPORT_DEFINITION,
    UNKNOWN;

    public static RuleType fromHint(String hint) {
        if (hint == null || hint.isBlank()) {
            return UNKNOWN;
        }

        String normalized = hint.toLowerCase(Locale.ROOT);

        if (normalized.contains("case") && normalized.contains("type")) {
            return CASE_TYPE;
        }
        if (normalized.contains("work-cover")) {
            return CASE_TYPE;
        }
        if (normalized.contains("flow action") || normalized.contains("flow_action") || normalized.contains("flowaction")) {
            return FLOW_ACTION;
        }
        if (normalized.contains("flow")) {
            return FLOW;
        }
        if (normalized.contains("activity")) {
            return ACTIVITY;
        }
        if (normalized.contains("data transform") || normalized.contains("datatransform") || normalized.contains("data_transform")) {
            return DATA_TRANSFORM;
        }
        if (normalized.contains("service") && normalized.contains("rest")) {
            return SERVICE_REST;
        }
        if (normalized.contains("declare") && normalized.contains("trigger")) {
            return DECLARE_TRIGGER;
        }
        if (normalized.contains("decision") && normalized.contains("table")) {
            return DECISION_TABLE;
        }
        if (normalized.contains("decision") && normalized.contains("tree")) {
            return DECISION_TREE;
        }
        if (normalized.equals("when") || normalized.contains("when rule")) {
            return WHEN_RULE;
        }
        if (normalized.contains("declare") && normalized.contains("expression")) {
            return DECLARE_EXPRESSION;
        }
        if (normalized.contains("correspondence")) {
            return CORRESPONDENCE;
        }
        if (normalized.contains("section")) {
            return SECTION;
        }
        if (normalized.contains("report") && normalized.contains("definition")) {
            return REPORT_DEFINITION;
        }

        return UNKNOWN;
    }
}
