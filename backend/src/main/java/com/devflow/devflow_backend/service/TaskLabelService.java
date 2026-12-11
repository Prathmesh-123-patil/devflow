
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

@Service
public class TaskLabelService {

    private final TaskRepository taskRepository;
    private final LabelRepository labelRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final TaskActivityService taskActivityService;

    public TaskLabelService(
            TaskRepository taskRepository,
            LabelRepository labelRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            TaskActivityService taskActivityService) {

        this.taskRepository = taskRepository;
        this.labelRepository = labelRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.taskActivityService = taskActivityService;
    }

    @Transactional
    public List<LabelResponse> assignLabel(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long labelId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);
        Label label = getLabel(labelId, project);

        // Record activity only when the label is newly assigned.
        if (!task.getLabels().contains(label)) {

            task.addLabel(label);
            taskRepository.save(task);

            taskActivityService.recordActivity(
                    task,
                    user,
                    "LABEL_ASSIGNED",
                    "Label '" + label.getName()
                            + "' assigned to task: " + task.getTitle()
            );
        }

        return toResponses(task);
    }

    @Transactional
    public List<LabelResponse> removeLabel(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long labelId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);
        Label label = getLabel(labelId, project);

        // Record activity only when the label was assigned.
        if (task.getLabels().contains(label)) {

            task.removeLabel(label);
            taskRepository.save(task);

            taskActivityService.recordActivity(
                    task,
                    user,
                    "LABEL_REMOVED",
                    "Label '" + label.getName()
                            + "' removed from task: " + task.getTitle()
            );
        }

        return toResponses(task);
    }

    @Transactional(readOnly = true)
    public List<LabelResponse> getTaskLabels(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);

        return toResponses(task);
    }

    private Project getProject(Long organizationId, Long projectId) {

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId().equals(organization.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Project not found in organization");
        }

        return project;
    }

    private Task getTask(Long taskId, Project project) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (!task.getProject().getId().equals(project.getId())
                || task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Active task not found");
        }

        return task;
    }

    private Label getLabel(Long labelId, Project project) {

        return labelRepository.findByIdAndProject(labelId, project)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Label not found in project"));
    }

    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));
    }

    private void checkMembership(Organization organization, User user) {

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

    private List<LabelResponse> toResponses(Task task) {

        return task.getLabels()
                .stream()
                .map(label -> new LabelResponse(
                        label.getId(),
                        label.getName(),
                        label.getColor(),
                        label.getProject().getId(),
                        label.getCreatedAt()
                ))
                .toList();
    }
}
