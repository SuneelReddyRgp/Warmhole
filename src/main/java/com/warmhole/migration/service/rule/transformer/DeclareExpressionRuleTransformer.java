package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.rule.parser.XmlJsonHelper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeclareExpressionRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.DECLARE_EXPRESSION;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String pkg = defaultPackage(packageName);
        String className = toClassName(rule.ruleName()) + "ExpressionEvaluator";

        String target = XmlJsonHelper.firstNonBlank(rule.attributes().get("target"), "RiskBand");
        String expression = XmlJsonHelper.firstNonBlank(rule.attributes().get("expression"), "TODO_EXPRESSION");

        String javaCode = "package " + pkg + ";\n\n"
            + "import java.util.Map;\n\n"
            + "public class " + className + " {\n"
            + "    public Object evaluate(Map<String, Object> page) {\n"
            + "        // Target: " + target + "\n"
            + "        // Expression: " + expression + "\n"
            + "        // TODO convert Pega expression to Java code or FEEL expression.\n"
            + "        return null;\n"
            + "    }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(new MigrationArtifact(className + ".java", "text/x-java", javaCode));
        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Declare expression conversion depends on proprietary functions and should be validated manually.")
        );
    }
}
