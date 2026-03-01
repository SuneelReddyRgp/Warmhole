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
public class ActivityRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.ACTIVITY;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        List<String> methods = extractStepMethods(rule.rootNode());
        String className = toClassName(rule.ruleName()) + "ActivityDelegate";
        String pkg = defaultPackage(packageName);

        StringBuilder comments = new StringBuilder();
        for (String method : methods) {
            comments.append("        // Pega step: ").append(method).append("\n");
        }

        String javaCode = "package " + pkg + ";\n\n"
            + "import java.util.Map;\n\n"
            + "public class " + className + " {\n"
            + "    public void execute(Map<String, Object> variables) {\n"
            + comments
            + "        // TODO implement activity behavior in Java.\n"
            + "    }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(javaArtifact(rule, "ActivityDelegate", javaCode));
        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Activity method calls and Obj-* operations require manual implementation review.")
        );
    }

    private List<String> extractStepMethods(JsonNode root) {
        List<JsonNode> stepNodes = XmlJsonHelper.collectByName(root, "step");
        List<String> methods = new ArrayList<>();

        for (JsonNode step : stepNodes) {
            methods.add(XmlJsonHelper.firstNonBlank(
                XmlJsonHelper.attribute(step, "method"),
                XmlJsonHelper.attribute(step, "name"),
                "UnknownMethod"
            ));
        }

        if (methods.isEmpty()) {
            methods.add("Property-Set");
            methods.add("Call-Activity");
        }

        return methods;
    }
}
