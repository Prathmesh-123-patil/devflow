
package com.devflow.devflow_backend.entity;

import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.enums.TaskPriority;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;

@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskPriority priority;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(nullable = false)
    private boolean dueDateReminderSent = false;

    @Column(nullable = false)
    private boolean overdueNotificationSent = false;

    @Column(nullable = false)
    private boolean deleted = false;

    private Instant deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    private User deletedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id")
    private Sprint sprint;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    // Task Labels relationship
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "task_labels",
            joinColumns = @JoinColumn(name = "task_id"),
            inverseJoinColumns = @JoinColumn(name = "label_id"),
            uniqueConstraints = @UniqueConstraint(
                    columnNames = {"task_id", "label_id"}
            )
    )
    private Set<Label> labels = new HashSet<>();

    // Task Comments relationship
    @OneToMany(
            mappedBy = "task",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private Set<TaskComment> comments = new HashSet<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Task() {
    }

    public Task(
            String title,
            String description,
            TaskStatus status,
            TaskPriority priority,
            LocalDate dueDate,
            Project project,
            User assignedTo,
            User createdBy) {

        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.project = project;
        this.assignedTo = assignedTo;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();

        this.dueDateReminderSent = false;
        this.overdueNotificationSent = false;
        this.deleted = false;
    }

    // Getters

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Project getProject() {
        return project;
    }

    public Sprint getSprint() {
        return sprint;
    }

    public User getAssignedTo() {
        return assignedTo;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isDueDateReminderSent() {
        return dueDateReminderSent;
    }

    public void setDueDateReminderSent(boolean dueDateReminderSent) {
        this.dueDateReminderSent = dueDateReminderSent;
    }

    public boolean isOverdueNotificationSent() {
        return overdueNotificationSent;
    }

    public void setOverdueNotificationSent(boolean overdueNotificationSent) {
        this.overdueNotificationSent = overdueNotificationSent;
    }

    // Soft delete getters

    public boolean isDeleted() {
        return deleted;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public User getDeletedBy() {
        return deletedBy;
    }

    // Soft delete operation

    public void softDelete(User deletedBy) {
        this.deleted = true;
        this.deletedAt = Instant.now();
        this.deletedBy = deletedBy;
    }

    // Restore task

    public void restore() {
        this.deleted = false;
        this.deletedAt = null;
        this.deletedBy = null;
    }

    // Update task details

    public void updateDetails(
            String title,
            String description,
            TaskStatus status,
            TaskPriority priority,
            LocalDate dueDate,
            User assignedTo) {

        boolean dueDateChanged =
                !Objects.equals(this.dueDate, dueDate);

        boolean assigneeChanged =
                !Objects.equals(this.assignedTo, assignedTo);

        if (dueDateChanged || assigneeChanged) {
            this.dueDateReminderSent = false;
            this.overdueNotificationSent = false;
        }

        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.assignedTo = assignedTo;
    }

    // Assign task to sprint

    public void assignToSprint(Sprint sprint) {
        this.sprint = sprint;
    }

    // Task Labels methods

    public Set<Label> getLabels() {
        return labels;
    }

    public void addLabel(Label label) {
        this.labels.add(label);
    }

    public void removeLabel(Label label) {
        this.labels.remove(label);
    }

    public void clearLabels() {
        this.labels.clear();
    }

    // Task Comments methods

    public Set<TaskComment> getComments() {
        return comments;
    }

    public void addComment(TaskComment comment) {
        comments.add(comment);
    }

    public void removeComment(TaskComment comment) {
        comments.remove(comment);
    }
}
