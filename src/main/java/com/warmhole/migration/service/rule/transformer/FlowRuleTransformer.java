package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.parser.ParseResult;
import com.warmhole.migration.service.parser.PegaFlowXmlParser;
import com.warmhole.migration.service.transformer.BpmnXmlTransformer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class FlowRuleTransformer extends BaseTransformer implements RuleTransformer {

    private final PegaFlowXmlParser flowParser;
    private final BpmnXmlTransformer bpmnXmlTransformer;

    public FlowRuleTransformer(PegaFlowXmlParser flowParser, BpmnXmlTransformer bpmnXmlTransformer) {
        this.flowParser = flowParser;
        this.bpmnXmlTransformer = bpmnXmlTransformer;
    }

    @Override
    public RuleType supportedType() {
        return RuleType.FLOW;
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        ParseResult parseResult = flowParser.parse(rule.rootNode(), rule.processKey(), rule.ruleName());
        String bpmnXml = bpmnXmlTransformer.toBpmn(parseResult.processIr(), normalizeEngine(targetEngine));

        List<MigrationArtifact> artifacts = List.of(
            xmlArtifact(rule.processKey() + ".bpmn", bpmnXml)
        );

        List<MigrationWarning> warnings = new ArrayList<>(parseResult.warnings());
        warnings.add(new MigrationWarning(
            WarningSeverity.INFO,
            "ENGINE_HINT",
            "Flow migration generated BPMN for " + normalizeEngine(targetEngine) + "."
        ));

        return new RuleTransformResult(supportedType(), artifacts, warnings);
    }

    private String normalizeEngine(String targetEngine) {
        if (targetEngine == null || targetEngine.isBlank()) {
            return "activiti";
        }
        String normalized = targetEngine.trim().toLowerCase();
        return normalized.equals("camunda") ? "camunda" : "activiti";
    }
}
