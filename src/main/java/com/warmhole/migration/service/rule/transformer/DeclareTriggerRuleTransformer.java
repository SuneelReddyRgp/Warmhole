package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.rule.parser.XmlJsonHelper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeclareTriggerRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.DECLARE_TRIGGER;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String pkg = defaultPackage(packageName);
        String className = toClassName(rule.ruleName()) + "TriggerHandler";

        String eventType = XmlJsonHelper.firstNonBlank(rule.attributes().get("event"), "UPDATE");
        String whenCondition = XmlJsonHelper.firstNonBlank(rule.attributes().get("when"), "true");

        String javaCode = "package " + pkg + ";\n\n"
            + "import org.springframework.context.event.EventListener;\n"
            + "import org.springframework.stereotype.Component;\n"
            + "import java.util.Map;\n\n"
            + "@Component\n"
            + "public class " + className + " {\n"
            + "    @EventListener\n"
            + "    public void onEvent(Map<String, Object> event) {\n"
            + "        // Event: " + eventType + "\n"
            + "        // Condition: " + whenCondition + "\n"
            + "        // TODO implement trigger side-effects.\n"
            + "    }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(new MigrationArtifact(className + ".java", "text/x-java", javaCode));
        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Declare trigger database transactions and recursion controls must be manually verified.")
        );
    }
}
