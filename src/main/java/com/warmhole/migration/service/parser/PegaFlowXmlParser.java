package com.warmhole.migration.service.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.warmhole.migration.domain.ir.NodeIr;
import com.warmhole.migration.domain.ir.NodeType;
import com.warmhole.migration.domain.ir.ProcessIr;
import com.warmhole.migration.domain.ir.TransitionIr;
import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class PegaFlowXmlParser {

    private final XmlMapper xmlMapper;

    public PegaFlowXmlParser() {
        this.xmlMapper = new XmlMapper();
    }

    public ParseResult parse(String xml, String processKeyOverride, String processNameOverride) {
        JsonNode root;
        try {
            root = xmlMapper.readTree(xml);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid XML payload", exception);
        }
        return parse(root, processKeyOverride, processNameOverride);
    }

    public ParseResult parse(JsonNode xmlTree, String processKeyOverride, String processNameOverride) {
        JsonNode root = unwrapDocumentRoot(xmlTree);

        String detectedName = firstNonBlank(
            processNameOverride,
            findRootName(root),
            "Imported Pega Flow"
        );

        String detectedKey = firstNonBlank(
            processKeyOverride,
            toProcessKey(detectedName)
        );

        List<NodeIr> nodes = parseNodes(root);
        List<TransitionIr> transitions = parseTransitions(root);
        List<MigrationWarning> warnings = new ArrayList<>();

        if (nodes.isEmpty()) {
            warnings.add(new MigrationWarning(
                WarningSeverity.WARNING,
                "NO_NODES",
                "No flow nodes were discovered. Output BPMN will contain only start and end placeholders."
            ));
        }

        for (NodeIr node : nodes) {
            if (node.type() == NodeType.UNKNOWN) {
                warnings.add(new MigrationWarning(
                    WarningSeverity.WARNING,
                    "UNKNOWN_NODE_TYPE",
                    "Node '" + node.name() + "' has an unsupported type and was mapped as serviceTask."
                ));
            }
        }

        ProcessIr processIr = new ProcessIr(
            "PEGA",
            detectedKey,
            detectedName,
            nodes,
            transitions
        );

        return new ParseResult(processIr, warnings);
    }

    private JsonNode unwrapDocumentRoot(JsonNode tree) {
        if (tree == null) {
            throw new IllegalArgumentException("Empty XML payload");
        }

        if (tree.isObject() && tree.size() == 1) {
            JsonNode child = tree.elements().next();
            if (child != null && child.isObject()) {
                return child;
            }
        }
        return tree;
    }

    private List<NodeIr> parseNodes(JsonNode root) {
        List<JsonNode> candidates = new ArrayList<>();
        collectNodesByName(root, candidates, "shape", "step", "assignment", "task");

        List<NodeIr> nodes = new ArrayList<>();
        int fallbackIndex = 1;

        for (JsonNode candidate : candidates) {
            String id = firstNonBlank(
                attribute(candidate, "id"),
                attribute(candidate, "name"),
                "node_" + fallbackIndex
            );

            String name = firstNonBlank(
                attribute(candidate, "name"),
                attribute(candidate, "label"),
                id
            );

            String rawType = firstNonBlank(
                attribute(candidate, "type"),
                attribute(candidate, "shapeType"),
                candidate.getNodeType().name()
            );

            NodeType nodeType = mapNodeType(rawType, name);
            nodes.add(new NodeIr(id, name, nodeType, Map.of("sourceType", rawType)));
            fallbackIndex++;
        }

        return nodes;
    }

    private List<TransitionIr> parseTransitions(JsonNode root) {
        List<JsonNode> candidates = new ArrayList<>();
        collectNodesByName(root, candidates, "connector", "transition", "link");

        List<TransitionIr> transitions = new ArrayList<>();
        int fallbackIndex = 1;

        for (JsonNode candidate : candidates) {
            String id = firstNonBlank(attribute(candidate, "id"), "transition_" + fallbackIndex);
            String from = firstNonBlank(attribute(candidate, "from"), attribute(candidate, "fromId"));
            String to = firstNonBlank(attribute(candidate, "to"), attribute(candidate, "toId"));

            if (from == null || to == null) {
                fallbackIndex++;
                continue;
            }

            String condition = firstNonBlank(attribute(candidate, "when"), attribute(candidate, "condition"));
            transitions.add(new TransitionIr(id, from, to, condition, Map.of()));
            fallbackIndex++;
        }

        return transitions;
    }

    private void collectNodesByName(JsonNode node, List<JsonNode> collector, String... names) {
        if (node == null) {
            return;
        }

        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String localName = field.getKey();

                if (localName.startsWith("@") || localName.equals("")) {
                    continue;
                }

                JsonNode value = field.getValue();
                if (matches(localName, names)) {
                    if (value.isArray()) {
                        value.forEach(collector::add);
                    } else {
                        collector.add(value);
                    }
                }

                collectNodesByName(value, collector, names);
            }
        } else if (node.isArray()) {
            node.forEach(child -> collectNodesByName(child, collector, names));
        }
    }

    private boolean matches(String actualName, String... expectedNames) {
        for (String expected : expectedNames) {
            if (actualName.equalsIgnoreCase(expected)) {
                return true;
            }
        }
        return false;
    }

    private String findRootName(JsonNode root) {
        if (root == null || !root.isObject()) {
            return null;
        }

        String[] keys = {"@name", "name", "@pyName", "@pyLabel"};
        for (String key : keys) {
            JsonNode value = root.get(key);
            if (value != null && !value.asText().isBlank()) {
                return value.asText();
            }
        }

        Iterator<String> fieldNames = root.fieldNames();
        if (fieldNames.hasNext()) {
            return fieldNames.next();
        }

        return null;
    }

    private String attribute(JsonNode node, String key) {
        String[] candidates = {"@" + key, key};
        for (String candidate : candidates) {
            JsonNode value = node.get(candidate);
            if (value != null && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String toProcessKey(String name) {
        if (name == null || name.isBlank()) {
            return "pega_process_" + UUID.randomUUID().toString().substring(0, 8);
        }

        String normalized = name
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");

        if (normalized.isBlank()) {
            return "pega_process_" + UUID.randomUUID().toString().substring(0, 8);
        }
        return normalized;
    }

    private NodeType mapNodeType(String rawType, String name) {
        String type = (rawType == null ? "" : rawType).toLowerCase(Locale.ROOT);
        String label = (name == null ? "" : name).toLowerCase(Locale.ROOT);

        if (type.contains("start") || label.equals("start")) {
            return NodeType.START;
        }
        if (type.contains("end") || label.equals("end")) {
            return NodeType.END;
        }
        if (type.contains("assignment") || type.contains("user") || type.contains("approval") || type.contains("manual")) {
            return NodeType.USER_TASK;
        }
        if (type.contains("decision") || type.contains("gateway") || type.contains("when")) {
            return NodeType.GATEWAY;
        }
        if (type.contains("utility") || type.contains("service") || type.contains("integration") || type.contains("activity")) {
            return NodeType.SERVICE_TASK;
        }

        return NodeType.UNKNOWN;
    }
}
