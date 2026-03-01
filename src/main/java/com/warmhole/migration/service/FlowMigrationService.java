package com.warmhole.migration.service;

import com.warmhole.migration.api.FlowMigrationRequest;
import com.warmhole.migration.api.FlowMigrationResponse;
import com.warmhole.migration.domain.ir.ProcessIr;
import com.warmhole.migration.domain.report.MigrationWarning;
import com.warmhole.migration.domain.report.WarningSeverity;
import com.warmhole.migration.service.parser.ParseResult;
import com.warmhole.migration.service.parser.PegaFlowXmlParser;
import com.warmhole.migration.service.transformer.BpmnXmlTransformer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class FlowMigrationService {

    private final PegaFlowXmlParser pegaFlowXmlParser;
    private final BpmnXmlTransformer bpmnXmlTransformer;

    public FlowMigrationService(PegaFlowXmlParser pegaFlowXmlParser, BpmnXmlTransformer bpmnXmlTransformer) {
        this.pegaFlowXmlParser = pegaFlowXmlParser;
        this.bpmnXmlTransformer = bpmnXmlTransformer;
    }

    public FlowMigrationResponse migrateFlow(FlowMigrationRequest request) {
        String targetEngine = normalizeEngine(request.targetEngine());
        ParseResult parseResult = pegaFlowXmlParser.parse(
            request.pegaFlowXml(),
            request.processKey(),
            request.processName()
        );

        ProcessIr processIr = parseResult.processIr();
        String bpmnXml = bpmnXmlTransformer.toBpmn(processIr, targetEngine);

        List<MigrationWarning> warnings = new ArrayList<>(parseResult.warnings());
        warnings.add(new MigrationWarning(
            WarningSeverity.INFO,
            "TARGET_ENGINE",
            "Generated BPMN configured for " + targetEngine + "."
        ));

        return new FlowMigrationResponse(
            processIr.processKey(),
            processIr.processName(),
            targetEngine,
            bpmnXml,
            processIr,
            warnings
        );
    }

    private String normalizeEngine(String engine) {
        if (engine == null || engine.isBlank()) {
            return "activiti";
        }

        String normalized = engine.trim().toLowerCase();
        if (!normalized.equals("camunda") && !normalized.equals("activiti")) {
            return "activiti";
        }
        return normalized;
    }
}
