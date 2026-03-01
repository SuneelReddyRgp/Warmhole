package com.warmhole.migration.api;

import com.warmhole.migration.service.FlowMigrationService;
import com.warmhole.migration.service.rule.ActivitiApplicationMigrationService;
import com.warmhole.migration.service.rule.RuleMigrationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/migrations")
public class MigrationController {

    private final FlowMigrationService flowMigrationService;
    private final RuleMigrationService ruleMigrationService;
    private final ActivitiApplicationMigrationService activitiApplicationMigrationService;

    public MigrationController(
        FlowMigrationService flowMigrationService,
        RuleMigrationService ruleMigrationService,
        ActivitiApplicationMigrationService activitiApplicationMigrationService
    ) {
        this.flowMigrationService = flowMigrationService;
        this.ruleMigrationService = ruleMigrationService;
        this.activitiApplicationMigrationService = activitiApplicationMigrationService;
    }

    @PostMapping("/flow")
    public FlowMigrationResponse migrateFlow(@Valid @RequestBody FlowMigrationRequest request) {
        return flowMigrationService.migrateFlow(request);
    }

    @PostMapping("/rule")
    public RuleMigrationResponse migrateRule(@Valid @RequestBody RuleMigrationRequest request) {
        return ruleMigrationService.migrate(request);
    }

    @PostMapping("/activiti/application")
    public ActivitiApplicationMigrationResponse migratePegaApplicationToActiviti(
        @Valid @RequestBody ActivitiApplicationMigrationRequest request
    ) {
        return activitiApplicationMigrationService.migrate(request);
    }
}
