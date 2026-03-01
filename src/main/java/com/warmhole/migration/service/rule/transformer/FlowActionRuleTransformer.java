package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FlowActionRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.FLOW_ACTION;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String className = toClassName(rule.ruleName()) + "FlowActionHandler";
        String pkg = defaultPackage(packageName);
        String javaCode = "package " + pkg + ";\n\n"
            + "import java.util.Map;\n\n"
            + "public class " + className + " {\n"
            + "    public Map<String, Object> execute(Map<String, Object> caseData) {\n"
            + "        // TODO map Pega flow action post-processing logic.\n"
            + "        return caseData;\n"
            + "    }\n"
            + "}\n";

        String formSchema = "{\n"
            + "  \"title\": \"" + rule.ruleName() + "\",\n"
            + "  \"type\": \"object\",\n"
            + "  \"properties\": {\n"
            + "    \"approval\": {\n"
            + "      \"type\": \"string\",\n"
            + "      \"enum\": [\"APPROVE\", \"REJECT\"]\n"
            + "    }\n"
            + "  }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(
            new MigrationArtifact(className + ".java", "text/x-java", javaCode),
            jsonArtifact(rule.processKey() + "_form.json", formSchema)
        );

        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Validate UI section mapping and local actions in flow action.")
        );
    }
}
