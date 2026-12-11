
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.enums.SprintStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SprintRepository extends JpaRepository<Sprint, Long> {

    // Find all sprints in a project
    List<Sprint> findByProjectOrderByCreatedAtDesc(Project project);

    // Find sprints using project ID
    List<Sprint> findByProjectId(Long projectId);

    // Find a specific sprint using sprint ID and project ID
    Optional<Sprint> findByIdAndProjectId(
            Long sprintId,
            Long projectId
    );

    // Find a specific sprint using sprint ID and Project
    Optional<Sprint> findByIdAndProject(
            Long sprintId,
            Project project
    );

    // Check duplicate sprint names within a project
    boolean existsByNameAndProject(
            String name,
            Project project
    );

    // Check whether a project already has a sprint with a particular status
    boolean existsByProjectAndStatus(
            Project project,
            SprintStatus status
    );
}
