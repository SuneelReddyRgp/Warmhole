package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GenericRuleTransformer extends BaseTransformer implements RuleTransformer {

    private static final List<RuleType> SUPPORTED_TYPES = List.of(
        RuleType.CORRESPONDENCE,
        RuleType.SECTION,
        RuleType.REPORT_DEFINITION,
        RuleType.UNKNOWN
    );

    @Override
    public RuleType supportedType() {
        return RuleType.UNKNOWN;
    }

    public boolean supports(RuleType type) {
        return SUPPORTED_TYPES.contains(type);
    }

    @Override
    public RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName) {
        String summary = "Rule Name: " + rule.ruleName() + "\n"
            + "Rule Type: " + rule.ruleType() + "\n"
            + "Attributes: " + rule.attributes() + "\n"
            + "Recommendation: Implement this rule as application service/view/report in Spring stack.\n";

        List<MigrationArtifact> artifacts = List.of(
            new MigrationArtifact(rule.processKey() + "_manual-review.txt", "text/plain", summary)
        );

        List<MigrationWarning> warnings = List.of(
            new MigrationWarning(
                WarningSeverity.WARNING,
                "UNSUPPORTED_RULE_AUTOMATION",
                "Automatic conversion for " + rule.ruleType() + " is not deterministic. A manual implementation scaffold was generated."
            )
        );

        return new RuleTransformResult(rule.ruleType(), artifacts, warnings);
    }
}
