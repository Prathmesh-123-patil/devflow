
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.LabelResponse;
import com.devflow.devflow_backend.entity.Label;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.User;

import com.devflow.devflow_backend.repository.LabelRepository;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class LabelService {

    private final LabelRepository labelRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public LabelService(
            LabelRepository labelRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            TaskRepository taskRepository) {

        this.labelRepository = labelRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    // CREATE LABEL
    @Transactional
    public LabelResponse createLabel(
            Long organizationId,
            Long projectId,
            String name,
            String color,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkOrganizationMembership(
                project.getOrganization(), user);

        String validName = validateName(name);
        String validColor = validateColor(color);

        if (labelRepository.existsByNameIgnoreCaseAndProject(
                validName, project)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Label already exists in this project");
        }

        Label label = new Label(
                validName,
                validColor,
                project);

        return toResponse(labelRepository.save(label));
    }

    // GET ALL PROJECT LABELS
    @Transactional(readOnly = true)
    public List<LabelResponse> getLabels(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkOrganizationMembership(
                project.getOrganization(), user);

        return labelRepository.findByProject(project)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // UPDATE LABEL
    @Transactional
    public LabelResponse updateLabel(
            Long organizationId,
            Long projectId,
            Long labelId,
            String name,
            String color,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkOrganizationMembership(
                project.getOrganization(), user);

        Label label = getLabel(labelId, project);

        String validName = validateName(name);
        String validColor = validateColor(color);

        if (labelRepository
                .existsByNameIgnoreCaseAndProjectAndIdNot(
                        validName, project, labelId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another label with this name already exists");
        }

        label.updateDetails(validName, validColor);

        return toResponse(labelRepository.save(label));
    }

    // DELETE LABEL
    @Transactional
    public void deleteLabel(
            Long organizationId,
            Long projectId,
            Long labelId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkOrganizationMembership(
                project.getOrganization(), user);

        Label label = getLabel(labelId, project);

        // Remove label associations from all tasks first.
        List<Task> tasks =
                taskRepository.findByLabelsContaining(label);

        for (Task task : tasks) {
            task.removeLabel(label);
        }

        taskRepository.saveAll(tasks);
        taskRepository.flush();

        labelRepository.delete(label);
    }

    // GET PROJECT
    private Project getProject(
            Long organizationId,
            Long projectId) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organization not found"));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"));

        if (!project.getOrganization().getId()
                .equals(organization.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        return project;
    }

    // GET USER
    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    // CHECK ORGANIZATION MEMBERSHIP
    private void checkOrganizationMembership(
            Organization organization,
            User user) {

        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization");
        }
    }

    // GET LABEL
    private Label getLabel(Long labelId, Project project) {

        return labelRepository.findByIdAndProject(
                labelId, project
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Label not found in this project"));
    }

    // VALIDATE LABEL NAME
    private String validateName(String name) {

        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Label name is required");
        }

        String validName = name.trim();

        if (validName.length() > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Label name cannot exceed 50 characters");
        }

        return validName;
    }

    // VALIDATE HEX COLOR
    private String validateColor(String color) {

        if (color == null || color.isBlank()) {
            return "#808080";
        }

        String validColor = color.trim().toUpperCase(Locale.ROOT);

        if (!validColor.matches("^#[0-9A-F]{6}$")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid color. Use HEX format like #FF5733");
        }

        return validColor;
    }

    // CONVERT ENTITY TO RESPONSE
    private LabelResponse toResponse(Label label) {

        return new LabelResponse(
                label.getId(),
                label.getName(),
                label.getColor(),
                label.getProject().getId(),
                label.getCreatedAt()
        );
    }
}
