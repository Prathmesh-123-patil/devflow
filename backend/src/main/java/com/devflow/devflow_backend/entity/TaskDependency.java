
package com.devflow.devflow_backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "task_dependencies",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"task_id", "depends_on_task_id"}
                )
        }
)
public class TaskDependency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Task that is blocked
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    // Task that must be completed first
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "depends_on_task_id", nullable = false)
    private Task dependsOnTask;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected TaskDependency() {
    }

    public TaskDependency(Task task, Task dependsOnTask) {
        this.task = task;
        this.dependsOnTask = dependsOnTask;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Task getTask() {
        return task;
    }

    public Task getDependsOnTask() {
        return dependsOnTask;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
