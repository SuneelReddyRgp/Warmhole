package com.warmhole.migration.service.transformer;

import com.warmhole.migration.domain.ir.NodeIr;
import com.warmhole.migration.domain.ir.NodeType;
import com.warmhole.migration.domain.ir.ProcessIr;
import com.warmhole.migration.domain.ir.TransitionIr;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class BpmnXmlTransformer {

    public String toBpmn(ProcessIr processIr, String targetEngine) {
        String processId = escapeXml(processIr.processKey());
        String processName = escapeXml(processIr.processName());
        boolean activiti = isActiviti(targetEngine);

        StringBuilder builder = new StringBuilder();
        builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        builder.append("<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ");
        builder.append("xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ");
        if (activiti) {
            builder.append("xmlns:activiti=\"http://activiti.org/bpmn\" ");
        }
        builder.append("targetNamespace=\"http://warmhole.io/migration\">\n");
        builder.append("  <bpmn:process id=\"").append(processId).append("\" name=\"").append(processName).append("\" isExecutable=\"true\">\n");

        List<NodeIr> nodes = processIr.nodes();
        List<TransitionIr> transitions = processIr.transitions();

        if (nodes.isEmpty()) {
            builder.append("    <bpmn:startEvent id=\"start_auto\" name=\"Start\"/>\n");
            builder.append("    <bpmn:endEvent id=\"end_auto\" name=\"End\"/>\n");
            builder.append("    <bpmn:sequenceFlow id=\"flow_auto\" sourceRef=\"start_auto\" targetRef=\"end_auto\"/>\n");
        } else {
            Set<String> explicitStartIds = new HashSet<>();
            Set<String> explicitEndIds = new HashSet<>();

            for (NodeIr node : nodes) {
                String id = escapeXml(safeNodeId(node.id()));
                String name = escapeXml(node.name());

                switch (node.type()) {
                    case START -> {
                        builder.append("    <bpmn:startEvent id=\"").append(id).append("\" name=\"").append(name).append("\"/>\n");
                        explicitStartIds.add(node.id());
                    }
                    case END -> {
                        builder.append("    <bpmn:endEvent id=\"").append(id).append("\" name=\"").append(name).append("\"/>\n");
                        explicitEndIds.add(node.id());
                    }
                    case USER_TASK -> {
                        builder.append("    <bpmn:userTask id=\"").append(id).append("\" name=\"").append(name).append("\"");
                        if (activiti) {
                            builder.append(" activiti:candidateGroups=\"case-workers\"");
                        }
                        builder.append("/>\n");
                    }
                    case GATEWAY -> builder.append("    <bpmn:exclusiveGateway id=\"").append(id).append("\" name=\"").append(name).append("\"/>\n");
                    case SERVICE_TASK, UNKNOWN -> {
                        builder.append("    <bpmn:serviceTask id=\"").append(id).append("\" name=\"").append(name).append("\"");
                        if (activiti) {
                            builder.append(" activiti:class=\"")
                                .append(escapeXml("com.warmhole.generated." + toJavaClassName(node.name()) + "Delegate"))
                                .append("\"");
                        }
                        builder.append("/>\n");
                    }
                }
            }

            int flowIndex = 1;
            for (TransitionIr transition : transitions) {
                String id = escapeXml(safeTransitionId(transition.id(), flowIndex));
                builder.append("    <bpmn:sequenceFlow id=\"").append(id)
                    .append("\" sourceRef=\"").append(escapeXml(safeNodeId(transition.fromNodeId())))
                    .append("\" targetRef=\"").append(escapeXml(safeNodeId(transition.toNodeId()))).append("\"");

                if (transition.condition() != null && !transition.condition().isBlank()) {
                    builder.append(">\n");
                    builder.append("      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
                        .append(escapeXml(transition.condition()))
                        .append("</bpmn:conditionExpression>\n");
                    builder.append("    </bpmn:sequenceFlow>\n");
                } else {
                    builder.append("/>\n");
                }
                flowIndex++;
            }

            if (transitions.isEmpty() && nodes.size() > 1) {
                for (int i = 0; i < nodes.size() - 1; i++) {
                    builder.append("    <bpmn:sequenceFlow id=\"flow_auto_").append(i + 1)
                        .append("\" sourceRef=\"").append(escapeXml(safeNodeId(nodes.get(i).id())))
                        .append("\" targetRef=\"").append(escapeXml(safeNodeId(nodes.get(i + 1).id())))
                        .append("\"/>\n");
                }
            }

            if (explicitStartIds.isEmpty()) {
                builder.append("    <bpmn:startEvent id=\"start_auto\" name=\"Start\"/>\n");
                builder.append("    <bpmn:sequenceFlow id=\"flow_auto_start\" sourceRef=\"start_auto\" targetRef=\"")
                    .append(escapeXml(safeNodeId(nodes.get(0).id()))).append("\"/>\n");
            }

            if (explicitEndIds.isEmpty()) {
                builder.append("    <bpmn:endEvent id=\"end_auto\" name=\"End\"/>\n");
                builder.append("    <bpmn:sequenceFlow id=\"flow_auto_end\" sourceRef=\"")
                    .append(escapeXml(safeNodeId(nodes.get(nodes.size() - 1).id())))
                    .append("\" targetRef=\"end_auto\"/>\n");
            }
        }

        builder.append("  </bpmn:process>\n");
        builder.append("</bpmn:definitions>\n");
        return builder.toString();
    }

    private boolean isActiviti(String targetEngine) {
        return targetEngine != null && targetEngine.trim().equalsIgnoreCase("activiti");
    }

    private String toJavaClassName(String value) {
        if (value == null || value.isBlank()) {
            return "GeneratedTask";
        }
        String sanitized = value.replaceAll("[^a-zA-Z0-9]+", " ").trim();
        if (sanitized.isBlank()) {
            return "GeneratedTask";
        }

        StringBuilder className = new StringBuilder();
        for (String token : sanitized.split("\\s+")) {
            if (!token.isBlank()) {
                className.append(Character.toUpperCase(token.charAt(0)));
                if (token.length() > 1) {
                    className.append(token.substring(1));
                }
            }
        }

        if (className.isEmpty()) {
            return "GeneratedTask";
        }
        if (Character.isDigit(className.charAt(0))) {
            className.insert(0, "T");
        }
        return className.toString();
    }

    private String safeNodeId(String id) {
        if (id == null || id.isBlank()) {
            return "node_unknown";
        }
        String sanitized = id.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        if (Character.isDigit(sanitized.charAt(0))) {
            return "n_" + sanitized;
        }
        return sanitized;
    }

    private String safeTransitionId(String id, int fallback) {
        if (id == null || id.isBlank()) {
            return "flow_" + fallback;
        }
        String sanitized = id.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        if (Character.isDigit(sanitized.charAt(0))) {
            return "f_" + sanitized;
        }
        return sanitized;
    }

    private String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;");
    }
}
