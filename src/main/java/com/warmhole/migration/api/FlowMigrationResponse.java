package com.warmhole.migration.api;

import com.warmhole.migration.domain.ir.ProcessIr;
import com.warmhole.migration.domain.report.MigrationWarning;

import java.util.List;

public record FlowMigrationResponse(
    String processKey,
    String processName,
    String targetEngine,
    String bpmnXml,
    ProcessIr processIr,
    List<MigrationWarning> warnings
) {
}