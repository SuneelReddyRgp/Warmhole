package com.warmhole.migration.domain.rule;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public record ParsedRule(
    RuleType ruleType,
    String ruleName,
    String processKey,
    JsonNode rootNode,
    Map<String, String> attributes
) {
}
