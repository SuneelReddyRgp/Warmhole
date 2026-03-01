package com.warmhole.migration.service.rule.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class PegaRuleParser {

    private final XmlMapper xmlMapper;

    public PegaRuleParser() {
        this.xmlMapper = new XmlMapper();
    }

    public ParsedRule parse(String xml, String processKeyOverride, String ruleNameOverride) {
        JsonNode document;
        try {
            document = xmlMapper.readTree(xml);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid XML payload", exception);
        }

        if (document == null || !document.fields().hasNext()) {
            throw new IllegalArgumentException("Empty XML payload");
        }

        String rootName;
        JsonNode rootNode;
        if (document.size() == 1) {
            Map.Entry<String, JsonNode> rootEntry = document.fields().next();
            rootName = rootEntry.getKey();
            rootNode = rootEntry.getValue();
        } else {
            rootNode = document;
            rootName = XmlJsonHelper.firstNonBlank(
                XmlJsonHelper.attribute(document, "ruleType"),
                XmlJsonHelper.attribute(document, "class"),
                XmlJsonHelper.attribute(document, "name"),
                "UnknownRule"
            );
        }

        String className = XmlJsonHelper.firstNonBlank(
            XmlJsonHelper.attribute(rootNode, "class"),
            XmlJsonHelper.attribute(rootNode, "ruleType"),
            rootName
        );

        RuleType ruleType = RuleType.fromHint(className);
        if (ruleType == RuleType.UNKNOWN) {
            ruleType = RuleType.fromHint(rootName);
        }

        String ruleName = XmlJsonHelper.firstNonBlank(
            ruleNameOverride,
            XmlJsonHelper.attribute(rootNode, "name"),
            XmlJsonHelper.attribute(rootNode, "pyLabel"),
            XmlJsonHelper.attribute(rootNode, "pyRuleName"),
            rootName
        );

        String processKey = XmlJsonHelper.firstNonBlank(
            processKeyOverride,
            toProcessKey(ruleName)
        );

        return new ParsedRule(
            ruleType,
            ruleName,
            processKey,
            rootNode,
            extractAttributes(rootNode)
        );
    }

    private Map<String, String> extractAttributes(JsonNode rootNode) {
        Map<String, String> attributes = new LinkedHashMap<>();
        rootNode.fields().forEachRemaining(field -> {
            if (field.getValue().isValueNode()) {
                if (field.getKey().startsWith("@")) {
                    attributes.put(field.getKey().substring(1), field.getValue().asText());
                } else {
                    attributes.put(field.getKey(), field.getValue().asText());
                }
            }
        });
        return attributes;
    }

    private String toProcessKey(String value) {
        if (value == null || value.isBlank()) {
            return "pega_rule_" + UUID.randomUUID().toString().substring(0, 8);
        }

        String normalized = value
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");

        if (normalized.isBlank()) {
            return "pega_rule_" + UUID.randomUUID().toString().substring(0, 8);
        }

        return normalized;
    }
}
