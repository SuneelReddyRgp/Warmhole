package com.warmhole.migration.service.parser;

import com.warmhole.migration.domain.ir.ProcessIr;
import com.warmhole.migration.domain.report.MigrationWarning;

import java.util.List;

public record ParseResult(
    ProcessIr processIr,
    List<MigrationWarning> warnings
) {
}