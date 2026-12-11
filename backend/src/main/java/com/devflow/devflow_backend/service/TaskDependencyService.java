
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.TaskDependencyResponse;
import com.devflow.devflow_backend.dto.TaskDependencyGraphResponse;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskDependency;
import com.devflow.devflow_backend.entity.User;

import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.TaskDependencyRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TaskDependencyService {

    private final TaskDependencyRepository dependencyRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public TaskDependencyService(
            TaskDependencyRepository dependencyRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.dependencyRepository = dependencyRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    // ADD DEPENDENCY
    @Transactional
    public TaskDependencyResponse addDependency(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long dependsOnTaskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);
        Task dependsOnTask = getTask(dependsOnTaskId, project);

        if (task.getId().equals(dependsOnTask.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A task cannot depend on itself");
        }

        if (dependencyRepository.existsByTaskAndDependsOnTask(
                task, dependsOnTask)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Dependency already exists");
        }

        // Prevent circular dependencies
        if (hasCircularDependency(dependsOnTask, task, new HashSet<>())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Circular dependency is not allowed");
        }

        TaskDependency dependency =
                new TaskDependency(task, dependsOnTask);

        TaskDependency saved =
                dependencyRepository.save(dependency);

        return toResponse(saved);
    }

    // GET TASKS THAT THIS TASK DEPENDS ON
    @Transactional(readOnly = true)
    public List<TaskDependencyResponse> getDependencies(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);

        return dependencyRepository.findByTask(task)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET TASKS THAT ARE BLOCKED BY THIS TASK
    @Transactional(readOnly = true)
    public List<TaskDependencyResponse> getDependents(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);

        return dependencyRepository.findByDependsOnTask(task)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // REMOVE DEPENDENCY
    @Transactional
    public void removeDependency(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long dependsOnTaskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        Task task = getTask(taskId, project);
        Task dependsOnTask = getTask(dependsOnTaskId, project);

        if (!dependencyRepository.existsByTaskAndDependsOnTask(
                task, dependsOnTask)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Dependency not found");
        }

        dependencyRepository.deleteByTaskAndDependsOnTask(
                task, dependsOnTask);
    }

    // PROJECT-LEVEL DEPENDENCY GRAPH
    @Transactional(readOnly = true)
    public TaskDependencyGraphResponse getDependencyGraph(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        checkMembership(project.getOrganization(), user);

        // Get all active tasks in the project
        List<Task> tasks =
                taskRepository.findByProjectAndDeletedFalse(project);

        // Convert tasks into graph nodes
        List<TaskDependencyGraphResponse.TaskNode> nodes =
                tasks.stream()
                        .map(task -> new TaskDependencyGraphResponse.TaskNode(
                                task.getId(),
                                task.getTitle(),
                                task.getStatus().name(),
                                task.getPriority().name()
                        ))
                        .toList();

        // Get project dependencies
        List<TaskDependency> projectDependencies =
                dependencyRepository.findByTask_Project_Id(projectId);

        // Convert dependencies into graph edges
        // Direction: prerequisite task -> dependent task
        List<TaskDependencyGraphResponse.DependencyEdge> edges =
                projectDependencies.stream()
                        .filter(dep ->
                                !dep.getTask().isDeleted()
                                        && !dep.getDependsOnTask().isDeleted()
                        )
                        .map(dep ->
                                new TaskDependencyGraphResponse.DependencyEdge(
                                        dep.getDependsOnTask().getId(),
                                        dep.getTask().getId()
                                )
                        )
                        .toList();

        return new TaskDependencyGraphResponse(nodes, edges);
    }

    // CIRCULAR DEPENDENCY CHECK
    private boolean hasCircularDependency(
            Task currentTask,
            Task targetTask,
            Set<Long> visited) {

        if (currentTask.getId().equals(targetTask.getId())) {
            return true;
        }

        if (!visited.add(currentTask.getId())) {
            return false;
        }

        List<TaskDependency> dependencies =
                dependencyRepository.findByTask(currentTask);

        for (TaskDependency dependency : dependencies) {

            if (hasCircularDependency(
                    dependency.getDependsOnTask(),
                    targetTask,
                    visited)) {

                return true;
            }
        }

        return false;
    }

    // PROJECT VALIDATION
    private Project getProject(Long organizationId, Long projectId) {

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
                    "Project not found in organization");
        }

        return project;
    }

    // TASK VALIDATION
    private Task getTask(Long taskId, Project project) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(project.getId())
                || task.isDeleted()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active task not found");
        }

        return task;
    }

    // USER VALIDATION
    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    // MEMBERSHIP VALIDATION
    private void checkMembership(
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

    // RESPONSE MAPPER
    private TaskDependencyResponse toResponse(
            TaskDependency dependency) {

        return new TaskDependencyResponse(
                dependency.getId(),
                dependency.getTask().getId(),
                dependency.getTask().getTitle(),
                dependency.getDependsOnTask().getId(),
                dependency.getDependsOnTask().getTitle(),
                dependency.getDependsOnTask().getStatus().name(),
                dependency.getCreatedAt()
        );
    }
}
