
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Label;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends
        JpaRepository<Task, Long>,
        JpaSpecificationExecutor<Task> {

    // EXISTING METHODS
    List<Task> findByProject(Project project);

    List<Task> findByProjectId(Long projectId);

    List<Task> findByAssignedTo(User user);

    List<Task> findByProjectAndStatus(
            Project project, TaskStatus status
    );

    List<Task> findByProjectAndPriority(
            Project project, TaskPriority priority
    );

    boolean existsByTitleAndProject(
            String title, Project project
    );

    List<Task> findBySprint(Sprint sprint);

    List<Task> findBySprintId(Long sprintId);

    long countBySprint(Sprint sprint);

    long countBySprintAndStatus(
            Sprint sprint, TaskStatus status
    );

    long countBySprintAndPriority(
            Sprint sprint, TaskPriority priority
    );

    long countBySprintAndDueDateBeforeAndStatusNot(
            Sprint sprint, LocalDate date, TaskStatus status
    );

    List<Task> findByDueDateAndAssignedToIsNotNullAndStatusNot(
            LocalDate dueDate, TaskStatus status
    );

    List<Task> findByDueDateBeforeAndAssignedToIsNotNullAndStatusNotAndOverdueNotificationSentFalse(
            LocalDate date, TaskStatus status
    );

    // ACTIVE TASK METHODS
    List<Task> findByProjectAndDeletedFalse(Project project);

    List<Task> findByProjectIdAndDeletedFalse(Long projectId);

    List<Task> findByAssignedToAndDeletedFalse(User user);

    List<Task> findByProjectAndStatusAndDeletedFalse(
            Project project, TaskStatus status
    );

    List<Task> findByProjectAndPriorityAndDeletedFalse(
            Project project, TaskPriority priority
    );

    boolean existsByTitleAndProjectAndDeletedFalse(
            String title, Project project
    );

    List<Task> findBySprintAndDeletedFalse(Sprint sprint);

    List<Task> findBySprintIdAndDeletedFalse(Long sprintId);

    long countBySprintAndDeletedFalse(Sprint sprint);

    long countBySprintAndStatusAndDeletedFalse(
            Sprint sprint, TaskStatus status
    );

    long countBySprintAndPriorityAndDeletedFalse(
            Sprint sprint, TaskPriority priority
    );

    long countBySprintAndDueDateBeforeAndStatusNotAndDeletedFalse(
            Sprint sprint, LocalDate date, TaskStatus status
    );

    List<Task> findByDueDateAndAssignedToIsNotNullAndStatusNotAndDeletedFalse(
            LocalDate dueDate, TaskStatus status
    );

    List<Task> findByDueDateBeforeAndAssignedToIsNotNullAndStatusNotAndOverdueNotificationSentFalseAndDeletedFalse(
            LocalDate date, TaskStatus status
    );

    // DELETED TASK METHODS
    List<Task> findByProjectAndDeletedTrue(Project project);

    // LABEL METHODS
    List<Task> findByLabelsContaining(Label label);
    // PROJECT DASHBOARD ANALYTICS

    long countByProjectIdAndDeletedFalse(Long projectId);

    long countByProjectIdAndStatusAndDeletedFalse(
            Long projectId, TaskStatus status
    );

    long countByProjectIdAndDueDateBeforeAndStatusNotAndDeletedFalse(
            Long projectId, LocalDate date, TaskStatus status
    );
}

