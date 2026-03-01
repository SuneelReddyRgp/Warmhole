package com.warmhole.migration.domain.ir;

import java.util.Map;

public record TransitionIr(
    String id,
    String fromNodeId,
    String toNodeId,
    String condition,
    Map<String, String> metadata
) {
}