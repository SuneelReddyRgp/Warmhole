package com.warmhole.migration.service.rule;

import com.warmhole.migration.api.ActivitiApplicationMigrationRequest;
import com.warmhole.migration.api.ActivitiApplicationMigrationResponse;
import com.warmhole.migration.api.RuleMigrationRequest;
import com.warmhole.migration.api.RuleMigrationResponse;
import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import com.warmhole.migration.domain.rule.MigrationArtifact;
import com.warmhole.migration.domain.rule.RuleType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ActivitiApplicationMigrationService {

    private final RuleMigrationService ruleMigrationService;

    public ActivitiApplicationMigrationService(RuleMigrationService ruleMigrationService) {
        this.ruleMigrationService = ruleMigrationService;
    }

    public ActivitiApplicationMigrationResponse migrate(ActivitiApplicationMigrationRequest request) {
        List<RuleMigrationResponse> results = new ArrayList<>();
        List<MigrationArtifact> artifacts = new ArrayList<>();
        List<MigrationWarning> warnings = new ArrayList<>();

        for (String ruleXml : request.pegaRuleXmls()) {
            RuleMigrationResponse result = ruleMigrationService.migrate(new RuleMigrationRequest(
                ruleXml,
                null,
                null,
                request.packageName(),
                "activiti"
            ));
            results.add(result);
            artifacts.addAll(result.artifacts());
            warnings.addAll(result.warnings());
        }

        ensureCoreCoverage(results, warnings);
        List<MigrationArtifact> uniqueArtifacts = uniquifyArtifacts(artifacts);

        return new ActivitiApplicationMigrationResponse(
            "activiti",
            results.size(),
            results,
            uniqueArtifacts,
            warnings
        );
    }

    private void ensureCoreCoverage(List<RuleMigrationResponse> results, List<MigrationWarning> warnings) {
        boolean hasCaseType = results.stream().anyMatch(result -> result.ruleType() == RuleType.CASE_TYPE);
        boolean hasFlow = results.stream().anyMatch(result -> result.ruleType() == RuleType.FLOW);

        if (!hasCaseType) {
            warnings.add(new MigrationWarning(
                WarningSeverity.WARNING,
                "MISSING_CASE_TYPE",
                "No Case Type rule was provided. Lifecycle stage mapping may be incomplete."
            ));
        }

        if (!hasFlow) {
            warnings.add(new MigrationWarning(
                WarningSeverity.WARNING,
                "MISSING_FLOW_RULE",
                "No Flow rule was provided. Generated artifact bundle may miss executable process routes."
            ));
        }
    }

    private List<MigrationArtifact> uniquifyArtifacts(List<MigrationArtifact> artifacts) {
        Map<String, Integer> seen = new HashMap<>();
        List<MigrationArtifact> unique = new ArrayList<>();

        for (MigrationArtifact artifact : artifacts) {
            int count = seen.getOrDefault(artifact.fileName(), 0);
            seen.put(artifact.fileName(), count + 1);

            if (count == 0) {
                unique.add(artifact);
                continue;
            }

            int extensionIndex = artifact.fileName().lastIndexOf('.');
            String renamed;
            if (extensionIndex > 0) {
                renamed = artifact.fileName().substring(0, extensionIndex)
                    + "_" + (count + 1)
                    + artifact.fileName().substring(extensionIndex);
            } else {
                renamed = artifact.fileName() + "_" + (count + 1);
            }

            unique.add(new MigrationArtifact(renamed, artifact.contentType(), artifact.content()));
        }

        return unique;
    }
}
