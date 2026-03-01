package com.warmhole.migration.service.rule;

import com.warmhole.migration.api.RuleMigrationRequest;
import com.warmhole.migration.api.RuleMigrationResponse;
import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;
import com.warmhole.migration.service.rule.parser.PegaRuleParser;
import com.warmhole.migration.service.rule.transformer.DecisionRuleTransformer;
import com.warmhole.migration.service.rule.transformer.GenericRuleTransformer;
import com.warmhole.migration.service.rule.transformer.RuleTransformResult;
import com.warmhole.migration.service.rule.transformer.RuleTransformer;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class RuleMigrationService {

    private final PegaRuleParser parser;
    private final Map<RuleType, RuleTransformer> transformers;
    private final DecisionRuleTransformer decisionRuleTransformer;
    private final GenericRuleTransformer genericRuleTransformer;

    public RuleMigrationService(
        PegaRuleParser parser,
        List<RuleTransformer> transformerBeans,
        DecisionRuleTransformer decisionRuleTransformer,
        GenericRuleTransformer genericRuleTransformer
    ) {
        this.parser = parser;
        this.decisionRuleTransformer = decisionRuleTransformer;
        this.genericRuleTransformer = genericRuleTransformer;

        this.transformers = new EnumMap<>(RuleType.class);
        for (RuleTransformer transformer : transformerBeans) {
            if (!(transformer instanceof DecisionRuleTransformer) && !(transformer instanceof GenericRuleTransformer)) {
                this.transformers.put(transformer.supportedType(), transformer);
            }
        }
    }

    public RuleMigrationResponse migrate(RuleMigrationRequest request) {
        ParsedRule parsedRule = parser.parse(request.pegaRuleXml(), request.processKey(), request.ruleName());

        RuleTransformResult transformResult = resolveTransformer(parsedRule.ruleType())
            .transform(parsedRule, request.targetEngine(), request.packageName());

        return new RuleMigrationResponse(
            transformResult.ruleType(),
            parsedRule.ruleName(),
            parsedRule.processKey(),
            normalizeEngine(request.targetEngine()),
            transformResult.artifacts(),
            transformResult.warnings(),
            parsedRule.attributes()
        );
    }

    private RuleTransformer resolveTransformer(RuleType ruleType) {
        if (decisionRuleTransformer.supports(ruleType)) {
            return decisionRuleTransformer;
        }
        if (genericRuleTransformer.supports(ruleType)) {
            return genericRuleTransformer;
        }

        RuleTransformer transformer = transformers.get(ruleType);
        if (transformer == null) {
            return genericRuleTransformer;
        }
        return transformer;
    }

    private String normalizeEngine(String targetEngine) {
        if (targetEngine == null || targetEngine.isBlank()) {
            return "activiti";
        }
        String normalized = targetEngine.trim().toLowerCase();
        if (normalized.equals("activiti") || normalized.equals("camunda")) {
            return normalized;
        }
        return "activiti";
    }
}
