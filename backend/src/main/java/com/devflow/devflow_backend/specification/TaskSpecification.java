
package com.devflow.devflow_backend.specification;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;

import org.springframework.data.jpa.domain.Specification;

public class TaskSpecification {

    private TaskSpecification() {
    }

    // Filter tasks by project ID
    public static Specification<Task> hasProject(Long projectId) {
        return (root, query, cb) ->
                cb.equal(root.get("project").get("id"), projectId);
    }

    // Only active tasks
    public static Specification<Task> isActive() {
        return (root, query, cb) ->
                cb.isFalse(root.get("deleted"));
    }

    // Search by title or description
    public static Specification<Task> search(String search) {
        return (root, query, cb) -> {

            if (search == null || search.trim().isEmpty()) {
                return cb.conjunction();
            }

            String keyword = "%" + search.toLowerCase().trim() + "%";

            return cb.or(
                    cb.like(cb.lower(root.get("title")), keyword),
                    cb.like(cb.lower(root.get("description")), keyword)
            );
        };
    }

    // Filter by status
    public static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) -> {

            if (status == null) {
                return cb.conjunction();
            }

            return cb.equal(root.get("status"), status);
        };
    }

    // Filter by priority
    public static Specification<Task> hasPriority(TaskPriority priority) {
        return (root, query, cb) -> {

            if (priority == null) {
                return cb.conjunction();
            }

            return cb.equal(root.get("priority"), priority);
        };
    }

    // Filter by assigned user
    public static Specification<Task> hasAssignee(Long assigneeId) {
        return (root, query, cb) -> {

            if (assigneeId == null) {
                return cb.conjunction();
            }

            return cb.equal(
                    root.get("assignedTo").get("id"),
                    assigneeId
            );
        };
    }

    // Filter tasks that have no assigned user
    public static Specification<Task> isUnassigned(boolean unassigned) {
        return (root, query, cb) -> {

            if (!unassigned) {
                return cb.conjunction();
            }

            return cb.isNull(root.get("assignedTo"));
        };
    }

    // Filter by label ID
    public static Specification<Task> hasLabel(Long labelId) {
        return (root, query, cb) -> {

            if (labelId == null) {
                return cb.conjunction();
            }

            query.distinct(true);

            return cb.equal(
                    root.join("labels").get("id"),
                    labelId
            );
        };
    }
}
