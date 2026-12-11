
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Label;
import com.devflow.devflow_backend.entity.Project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabelRepository extends JpaRepository<Label, Long> {

    List<Label> findByProject(Project project);

    Optional<Label> findByIdAndProject(Long id, Project project);

    boolean existsByNameIgnoreCaseAndProject(String name, Project project);

    boolean existsByNameIgnoreCaseAndProjectAndIdNot(
            String name,
            Project project,
            Long id
    );
}
