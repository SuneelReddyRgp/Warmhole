package com.warmhole.migration.service.rule.transformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.rule.parser.XmlJsonHelper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class CaseTypeRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.CASE_TYPE;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        List<String> stages = extractStages(rule.rootNode());
        String processKey = rule.processKey();
        String bpmn = buildCaseTypeBpmn(rule.ruleName(), processKey, stages, targetEngine);
        String javaClass = buildCaseModel(rule, packageName, stages);

        List<MigrationArtifact> artifacts = List.of(
            xmlArtifact(processKey + "_case.bpmn", bpmn),
            javaArtifact(rule, "Case", javaClass)
        );

        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Case lifecycle, SLA and stage-entry/exit automation should be reviewed manually.")
        );
    }

    private List<String> extractStages(JsonNode rootNode) {
        List<JsonNode> stageNodes = XmlJsonHelper.collectByName(rootNode, "stage", "stages");
        List<String> stages = new ArrayList<>();

        for (JsonNode node : stageNodes) {
            if (node.isArray()) {
                node.forEach(stage -> stages.add(XmlJsonHelper.firstNonBlank(
                    XmlJsonHelper.attribute(stage, "name"),
                    XmlJsonHelper.attribute(stage, "label"),
                    "Stage"
                )));
            } else {
                stages.add(XmlJsonHelper.firstNonBlank(
                    XmlJsonHelper.attribute(node, "name"),
                    XmlJsonHelper.attribute(node, "label"),
                    "Stage"
                ));
            }
        }

        if (stages.isEmpty()) {
            stages.add("Intake");
            stages.add("Resolution");
        }

        return stages;
    }

    private String buildCaseTypeBpmn(String ruleName, String processKey, List<String> stages, String targetEngine) {
        boolean activiti = targetEngine != null && targetEngine.trim().equalsIgnoreCase("activiti");
        StringBuilder builder = new StringBuilder();
        builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        builder.append("<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ");
        if (activiti) {
            builder.append("xmlns:activiti=\"http://activiti.org/bpmn\" ");
        }
        builder.append("targetNamespace=\"http://warmhole.io/case\">\n");
        builder.append("  <bpmn:process id=\"").append(processKey).append("\" name=\"").append(ruleName).append("\" isExecutable=\"true\">\n");
        builder.append("    <bpmn:startEvent id=\"start\" name=\"Case Created\"/>\n");

        for (int i = 0; i < stages.size(); i++) {
            builder.append("    <bpmn:userTask id=\"stage_").append(i + 1).append("\" name=\"").append(stages.get(i)).append("\"");
            if (activiti) {
                builder.append(" activiti:candidateGroups=\"case-workers\"");
            }
            builder.append("/>\n");
        }

        builder.append("    <bpmn:endEvent id=\"end\" name=\"Case Resolved\"/>\n");
        builder.append("    <bpmn:sequenceFlow id=\"flow_start\" sourceRef=\"start\" targetRef=\"stage_1\"/>\n");

        for (int i = 0; i < stages.size() - 1; i++) {
            builder.append("    <bpmn:sequenceFlow id=\"flow_").append(i + 1).append("\" sourceRef=\"stage_").append(i + 1)
                .append("\" targetRef=\"stage_").append(i + 2).append("\"/>\n");
        }

        builder.append("    <bpmn:sequenceFlow id=\"flow_end\" sourceRef=\"stage_").append(stages.size()).append("\" targetRef=\"end\"/>\n");
        builder.append("  </bpmn:process>\n");
        builder.append("</bpmn:definitions>\n");
        return builder.toString();
    }

    private String buildCaseModel(ParsedRule rule, String packageName, List<String> stages) {
        String pkg = defaultPackage(packageName);
        String className = toClassName(rule.ruleName()) + "Case";

        StringBuilder constants = new StringBuilder();
        for (String stage : stages) {
            constants.append("    public static final String STAGE_")
                .append(toConstant(stage))
                .append(" = \"")
                .append(stage)
                .append("\";\n");
        }

        return "package " + pkg + ";\n\n"
            + "public class " + className + " {\n"
            + "    private String caseId;\n"
            + "    private String status;\n"
            + constants
            + "    public String getCaseId() {\n"
            + "        return caseId;\n"
            + "    }\n\n"
            + "    public void setCaseId(String caseId) {\n"
            + "        this.caseId = caseId;\n"
            + "    }\n\n"
            + "    public String getStatus() {\n"
            + "        return status;\n"
            + "    }\n\n"
            + "    public void setStatus(String status) {\n"
            + "        this.status = status;\n"
            + "    }\n"
            + "}\n";
    }
}
