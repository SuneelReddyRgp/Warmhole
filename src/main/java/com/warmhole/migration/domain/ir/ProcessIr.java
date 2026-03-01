package com.warmhole.migration.domain.ir;

import java.util.List;

public record ProcessIr(
    String sourceSystem,
    String processKey,
    String processName,
    List<NodeIr> nodes,
    List<TransitionIr> transitions
) {
}