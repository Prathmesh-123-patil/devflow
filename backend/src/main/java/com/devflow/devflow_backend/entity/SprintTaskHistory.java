package com.devflow.devflow_backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "sprint_task_history")
public class SprintTaskHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id", nullable = false)
    private Sprint sprint;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(name = "added_at", nullable = false, updatable = false)
    private Instant addedAt;

    @Column(name = "removed_at")
    private Instant removedAt;

    protected SprintTaskHistory() {
    }

    public SprintTaskHistory(Sprint sprint, Task task) {
        this.sprint = sprint;
        this.task = task;
        this.addedAt = Instant.now();
    }

    public void removeFromSprint() {
        this.removedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Sprint getSprint() {
        return sprint;
    }

    public Task getTask() {
        return task;
    }

    public Instant getAddedAt() {
        return addedAt;
    }

    public Instant getRemovedAt() {
        return removedAt;
    }
}