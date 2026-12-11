
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.ProjectMember;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.ProjectRole;
import com.devflow.devflow_backend.repository.ProjectMemberRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectAccessService {

    private final ProjectMemberRepository projectMemberRepository;

    public ProjectAccessService(
            ProjectMemberRepository projectMemberRepository) {
        this.projectMemberRepository = projectMemberRepository;
    }

    // GET USER ROLE IN PROJECT
    @Transactional
    public ProjectRole getRole(Project project, User user) {

        // Project creator is always OWNER
        if (project.getCreatedBy().getId().equals(user.getId())) {
            return ProjectRole.OWNER;
        }

        return projectMemberRepository
                .findByProjectAndUser(project, user)
                .map(ProjectMember::getRole)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not a member of this project"
                ));
    }

    // CHECK READ ACCESS
    @Transactional(readOnly = true)
    public void checkReadAccess(Project project, User user) {
        getRole(project, user);
    }

    // CHECK TASK WRITE ACCESS
    @Transactional(readOnly = true)
    public void checkWriteAccess(Project project, User user) {

        ProjectRole role = getRole(project, user);

        if (role == ProjectRole.VIEWER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "VIEWER cannot modify project tasks"
            );
        }
    }

    // CHECK ADMIN ACCESS
    @Transactional(readOnly = true)
    public void checkAdminAccess(Project project, User user) {

        ProjectRole role = getRole(project, user);

        if (role != ProjectRole.OWNER
                && role != ProjectRole.ADMIN) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only OWNER or ADMIN can perform this operation"
            );
        }
    }
}
