
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskDependency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskDependencyRepository
        extends JpaRepository<TaskDependency, Long> {

    List<TaskDependency> findByTask(Task task);

    List<TaskDependency> findByDependsOnTask(Task task);

    boolean existsByTaskAndDependsOnTask(
            Task task,
            Task dependsOnTask
    );

    void deleteByTaskAndDependsOnTask(
            Task task,
            Task dependsOnTask
    );

    void deleteByTaskOrDependsOnTask(
            Task task,
            Task dependsOnTask
    );

    // Get dependencies belonging to a project
    List<TaskDependency> findByTask_Project_Id(Long projectId);
}
