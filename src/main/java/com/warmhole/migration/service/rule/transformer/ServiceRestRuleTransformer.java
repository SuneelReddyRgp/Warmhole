package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.rule.parser.XmlJsonHelper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ServiceRestRuleTransformer extends BaseTransformer implements RuleTransformer {

    @Override
    public RuleType supportedType() {
        return RuleType.SERVICE_REST;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String pkg = defaultPackage(packageName);
        String className = toClassName(rule.ruleName()) + "Controller";
        String path = XmlJsonHelper.firstNonBlank(rule.attributes().get("path"), "/api/" + rule.processKey());
        String method = XmlJsonHelper.firstNonBlank(rule.attributes().get("method"), "POST").toUpperCase();

        String mappingAnnotation = switch (method) {
            case "GET" -> "@GetMapping";
            case "PUT" -> "@PutMapping";
            case "DELETE" -> "@DeleteMapping";
            default -> "@PostMapping";
        };

        String javaCode = "package " + pkg + ";\n\n"
            + "import org.springframework.web.bind.annotation.*;\n"
            + "import java.util.Map;\n\n"
            + "@RestController\n"
            + "@RequestMapping(\"" + path + "\")\n"
            + "public class " + className + " {\n"
            + "    " + mappingAnnotation + "\n"
            + "    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> payload) {\n"
            + "        // TODO map request/response from Pega service package.\n"
            + "        return payload == null ? Map.of(\"status\", \"ok\") : payload;\n"
            + "    }\n"
            + "}\n";

        List<MigrationArtifact> artifacts = List.of(new MigrationArtifact(className + ".java", "text/x-java", javaCode));
        return new RuleTransformResult(
            supportedType(),
            artifacts,
            manualReviewWarning("Authentication, service-level mapping and error contracts need manual hardening.")
        );
    }
}
