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
public class DataTransformRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.DATA_TRANSFORM;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String className = toClassName(rule.ruleName()) + "Mapper";
        String pkg = defaultPackage(packageName);

        List<String> mappings = extractMappings(rule.rootNode());
        StringBuilder mappingBody = new StringBuilder();
        for (String mapping : mappings) {
            mappingBody.append("        // ").append(mapping).append("\n");
        }

        String javaCode = "package " + pkg + ";\n\n"
            + "import java.util.Map;\n\n"
            + "public class " + className + " {\n"
            + "    public void apply(Map<String, Object> primaryPage) {\n"
            + mappingBody
            + "        // TODO convert each set/remove/append action to Java logic.\n"
            + "    }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(new MigrationArtifact(className + ".java", "text/x-java", javaCode));

        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Data transform pages, loops and conditions need semantic validation after migration.")
        );
    }

    private List<String> extractMappings(JsonNode root) {
        List<JsonNode> actions = XmlJsonHelper.collectByName(root, "action", "step");
        List<String> mappings = new ArrayList<>();

        for (JsonNode action : actions) {
            String target = XmlJsonHelper.attribute(action, "target");
            String source = XmlJsonHelper.attribute(action, "source");
            String type = XmlJsonHelper.firstNonBlank(XmlJsonHelper.attribute(action, "type"), "set");
            mappings.add(type + " " + (target == null ? "property" : target) + " <= " + (source == null ? "literal" : source));
        }

        if (mappings.isEmpty()) {
            mappings.add("set .Status <= \"NEW\"");
        }

        return mappings;
    }
}
