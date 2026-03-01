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
public class DecisionRuleTransformer extends BaseTransformer implements RuleTransformer {

    private static final List<RuleType> SUPPORTED_TYPES = List.of(
        RuleType.DECISION_TABLE,
        RuleType.DECISION_TREE,
        RuleType.WHEN_RULE
    );

    @Override
    public RuleType supportedType() {
        return RuleType.DECISION_TABLE;
    }

    public boolean supports(RuleType type) {
        return SUPPORTED_TYPES.contains(type);
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String dmn = buildDmn(rule);
        String javaCode = buildDecisionJava(rule, packageName);

        List<MigrationArtifact> artifacts = List.of(
            xmlArtifact(rule.processKey() + "_decision.dmn", dmn),
            javaArtifact(rule, "DecisionEvaluator", javaCode)
        );

        return new RuleTransformResult(
            rule.ruleType(),
            artifacts,
            manualReviewWarning("Complex decision branches and Java/Pega function calls require manual translation.")
        );
    }

    private String buildDmn(ParsedRule rule) {
        List<String> rows = extractRows(rule.rootNode());
        String decisionId = rule.processKey() + "Decision";

        StringBuilder rules = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            rules.append("      <rule id=\"rule_").append(i + 1).append("\">\n")
                .append("        <description>").append(rows.get(i)).append("</description>\n")
                .append("      </rule>\n");
        }

        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<definitions xmlns=\"https://www.omg.org/spec/DMN/20191111/MODEL/\" id=\"def_" + decisionId + "\" name=\"" + rule.ruleName() + "\" namespace=\"http://warmhole.io/dmn\">\n"
            + "  <decision id=\"" + decisionId + "\" name=\"" + rule.ruleName() + "\">\n"
            + "    <decisionTable id=\"table_" + decisionId + "\">\n"
            + rules
            + "    </decisionTable>\n"
            + "  </decision>\n"
            + "</definitions>\n";
    }

    private String buildDecisionJava(ParsedRule rule, String packageName) {
        String pkg = defaultPackage(packageName);
        String className = toClassName(rule.ruleName()) + "DecisionEvaluator";

        return "package " + pkg + ";\n\n"
            + "import java.util.Map;\n\n"
            + "public class " + className + " {\n"
            + "    public String evaluate(Map<String, Object> facts) {\n"
            + "        // TODO align with generated DMN decision table.\n"
            + "        return \"DEFAULT\";\n"
            + "    }\n"
            + "}\n";
    }

    private List<String> extractRows(JsonNode root) {
        List<JsonNode> candidates = XmlJsonHelper.collectByName(root, "row", "condition", "branch");
        List<String> rows = new ArrayList<>();

        for (JsonNode node : candidates) {
            rows.add(XmlJsonHelper.firstNonBlank(
                XmlJsonHelper.attribute(node, "when"),
                XmlJsonHelper.attribute(node, "if"),
                XmlJsonHelper.attribute(node, "result"),
                node.asText("rule")
            ));
        }

        if (rows.isEmpty()) {
            rows.add("default rule");
        }

        return rows;
    }
}
