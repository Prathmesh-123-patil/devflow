package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskStatusHistory;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.TaskStatusHistoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskStatusHistoryService {

    private final TaskStatusHistoryRepository historyRepository;

    public TaskStatusHistoryService(
            TaskStatusHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional
    public void recordStatusChange(
            Task task,
            TaskStatus fromStatus,
            TaskStatus toStatus,
            User changedBy) {

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                fromStatus,
                toStatus,
                changedBy
        );

        historyRepository.save(history);
    }
}