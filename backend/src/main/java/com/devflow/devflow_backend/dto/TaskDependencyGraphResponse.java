
package com.devflow.devflow_backend.dto;

import java.util.List;

public record TaskDependencyGraphResponse(
        List<TaskNode> tasks,
        List<DependencyEdge> dependencies
) {
    public record TaskNode(
            Long id,
            String title,
            String status,
            String priority
    ) {}

    public record DependencyEdge(
            Long fromTaskId,
            Long toTaskId
    ) {}
}
