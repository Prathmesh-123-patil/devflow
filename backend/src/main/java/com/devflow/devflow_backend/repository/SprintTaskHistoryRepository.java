package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.SprintTaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SprintTaskHistoryRepository
        extends JpaRepository<SprintTaskHistory, Long> {

    List<SprintTaskHistory> findBySprintIdOrderByAddedAtAsc(
            Long sprintId
    );

    List<SprintTaskHistory> findBySprintIdAndTaskIdInOrderByAddedAtAsc(
            Long sprintId,
            List<Long> taskIds
    );

    Optional<SprintTaskHistory> findFirstBySprintIdAndTaskIdAndRemovedAtIsNullOrderByAddedAtDesc(
            Long sprintId,
            Long taskId
    );
}