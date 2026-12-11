
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.ProjectMember;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.ProjectRole;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository
        extends JpaRepository<ProjectMember, Long> {

    List<ProjectMember> findByProject(Project project);

    Optional<ProjectMember> findByProjectAndUser(
            Project project,
            User user
    );

    boolean existsByProjectAndUser(
            Project project,
            User user
    );

    boolean existsByProjectAndRole(
            Project project,
            ProjectRole role
    );

    void deleteByProjectAndUser(
            Project project,
            User user
    );

    long countByProject(Project project);
}
