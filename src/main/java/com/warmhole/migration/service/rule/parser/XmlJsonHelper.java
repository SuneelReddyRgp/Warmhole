package com.warmhole.migration.service.rule.parser;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class XmlJsonHelper {

    private XmlJsonHelper() {
    }

    public static List<JsonNode> collectByName(JsonNode node, String... names) {
        List<JsonNode> collector = new ArrayList<>();
        collect(node, collector, names);
        return collector;
    }

    private static void collect(JsonNode node, List<JsonNode> collector, String... names) {
        if (node == null) {
            return;
        }

        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String localName = field.getKey();
                JsonNode value = field.getValue();

                if (!localName.startsWith("@") && matches(localName, names)) {
                    if (value.isArray()) {
                        value.forEach(collector::add);
                    } else {
                        collector.add(value);
                    }
                }

                collect(value, collector, names);
            }
        } else if (node.isArray()) {
            node.forEach(child -> collect(child, collector, names));
        }
    }

    public static String attribute(JsonNode node, String key) {
        if (node == null) {
            return null;
        }

        String[] candidates = {"@" + key, key};
        for (String candidate : candidates) {
            JsonNode value = node.get(candidate);
            if (value != null && !value.asText().isBlank()) {
                return value.asText();
            }
        }

        return null;
    }

    public static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    public static boolean matches(String actualName, String... expectedNames) {
        for (String expected : expectedNames) {
            if (actualName.equalsIgnoreCase(expected)) {
                return true;
            }
        }

        return false;
    }
}
