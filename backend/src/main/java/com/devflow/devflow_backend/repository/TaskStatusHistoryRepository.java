package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskStatusHistoryRepository
        extends JpaRepository<TaskStatusHistory, Long> {

    List<TaskStatusHistory> findByTaskIdOrderByChangedAtAsc(Long taskId);

    List<TaskStatusHistory> findByTaskIdInOrderByChangedAtAsc(
            List<Long> taskIds
    );
}