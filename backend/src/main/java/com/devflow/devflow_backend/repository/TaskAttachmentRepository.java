
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskAttachment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskAttachmentRepository
        extends JpaRepository<TaskAttachment, Long> {

    List<TaskAttachment> findByTaskOrderByUploadedAtDesc(Task task);

    Optional<TaskAttachment> findByIdAndTask(
            Long id,
            Task task
    );
}
