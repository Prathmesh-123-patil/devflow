
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskComment;
import com.devflow.devflow_backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskCommentRepository
        extends JpaRepository<TaskComment, Long> {

    List<TaskComment> findByTaskOrderByCreatedAtAsc(Task task);

    Optional<TaskComment> findByIdAndTask(Long id, Task task);

    List<TaskComment> findByUser(User user);
}
