package com.warmhole.migration.service.rule.transformer;

import com.warmhole.migration.domain.rule.ParsedRule;
import com.warmhole.migration.domain.rule.RuleType;

public interface RuleTransformer {

    RuleType supportedType();

    RuleTransformResult transform(ParsedRule rule, String targetEngine, String packageName);
}
