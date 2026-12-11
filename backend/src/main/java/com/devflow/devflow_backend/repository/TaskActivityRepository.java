
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskActivity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskActivityRepository
        extends JpaRepository<TaskActivity, Long> {

    // Find all activities of a task, newest first
    List<TaskActivity> findByTaskOrderByCreatedAtDesc(Task task);

    // Find activities using task ID
    List<TaskActivity> findByTaskIdOrderByCreatedAtDesc(Long taskId);

    // Find all activities belonging to a project, newest first
    Page<TaskActivity> findByTask_Project_IdOrderByCreatedAtDesc(
            Long projectId,
            Pageable pageable
    );
}
