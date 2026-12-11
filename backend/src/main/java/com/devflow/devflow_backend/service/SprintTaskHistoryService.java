
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.entity.SprintTaskHistory;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.repository.SprintTaskHistoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SprintTaskHistoryService {

    private final SprintTaskHistoryRepository historyRepository;

    public SprintTaskHistoryService(
            SprintTaskHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    // RECORD TASK ADDED TO SPRINT
    @Transactional
    public void recordTaskAdded(Sprint sprint, Task task) {

        SprintTaskHistory history =
                new SprintTaskHistory(sprint, task);

        historyRepository.save(history);
    }

    // RECORD TASK REMOVED FROM SPRINT
    @Transactional
    public void recordTaskRemoved(Long sprintId, Long taskId) {

        historyRepository
                .findFirstBySprintIdAndTaskIdAndRemovedAtIsNullOrderByAddedAtDesc(
                        sprintId,
                        taskId
                )
                .ifPresent(history -> {
                    history.removeFromSprint();
                    historyRepository.save(history);
                });
    }
}
