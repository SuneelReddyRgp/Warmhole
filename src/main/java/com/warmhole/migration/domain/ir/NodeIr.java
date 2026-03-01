package com.warmhole.migration.domain.ir;

import java.util.Map;

public record NodeIr(
    String id,
    String name,
    NodeType type,
    Map<String, String> metadata
) {
}