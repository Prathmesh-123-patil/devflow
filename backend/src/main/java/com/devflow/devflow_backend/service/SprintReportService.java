
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.SprintReportResponse;
import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.entity.SprintTaskHistory;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskStatusHistory;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.SprintRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.SprintTaskHistoryRepository;
import com.devflow.devflow_backend.repository.TaskStatusHistoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SprintReportService {

    private final SprintRepository sprintRepository;
    private final TaskRepository taskRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final SprintTaskHistoryRepository sprintTaskHistoryRepository;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;

    public SprintReportService(
            SprintRepository sprintRepository,
            TaskRepository taskRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            SprintTaskHistoryRepository sprintTaskHistoryRepository,
            TaskStatusHistoryRepository taskStatusHistoryRepository) {

        this.sprintRepository = sprintRepository;
        this.taskRepository = taskRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.sprintTaskHistoryRepository = sprintTaskHistoryRepository;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
    }

    // GENERATE SPRINT REPORT
    @Transactional(readOnly = true)
    public SprintReportResponse generateReport(
            Long organizationId,
            Long projectId,
            Long sprintId) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        User user = organizationRepository.findById(organizationId)
                .map(org -> org.getCreatedBy())
                .filter(owner -> owner.getEmail().equals(email))
                .orElseGet(() -> memberRepository
                        .findByOrganizationIdAndUserEmail(organizationId, email)
                        .map(member -> member.getUser())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "You are not a member of this organization"
                        )));

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId);

        long totalTasks =
                taskRepository.countBySprintAndDeletedFalse(sprint);

        long completedTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.DONE);

        long inProgressTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.IN_PROGRESS);

        long blockedTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.BLOCKED);

        long pendingTasks = totalTasks - completedTasks;

        long highPriorityTasks =
                taskRepository.countBySprintAndPriorityAndDeletedFalse(
                        sprint, TaskPriority.HIGH);

        long urgentTasks =
                taskRepository.countBySprintAndPriorityAndDeletedFalse(
                        sprint, TaskPriority.URGENT);

        long overdueTasks =
                taskRepository.countBySprintAndDueDateBeforeAndStatusNotAndDeletedFalse(
                        sprint, LocalDate.now(), TaskStatus.DONE);

        double progressPercentage = totalTasks == 0
                ? 0.0
                : (completedTasks * 100.0) / totalTasks;

        return new SprintReportResponse(
                sprint.getId(),
                sprint.getName(),
                sprint.getGoal(),
                sprint.getStatus(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                totalTasks,
                completedTasks,
                pendingTasks,
                inProgressTasks,
                blockedTasks,
                highPriorityTasks,
                urgentTasks,
                overdueTasks,
                Math.round(progressPercentage * 100.0) / 100.0
        );
    }

    // GENERATE HISTORICAL SPRINT BURNDOWN
    @Transactional(readOnly = true)
    public Map<String, Object> generateBurndown(
            Long organizationId,
            Long projectId,
            Long sprintId) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        // Validate organization membership and sprint access.
        getAuthorizedUser(organizationId, email);

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId);

        LocalDate startDate = sprint.getStartDate();
        LocalDate endDate = sprint.getEndDate();

        List<SprintTaskHistory> membershipHistory =
                sprintTaskHistoryRepository
                        .findBySprintIdOrderByAddedAtAsc(sprintId);

        Set<Long> taskIds = new LinkedHashSet<>();

        for (SprintTaskHistory history : membershipHistory) {
            taskIds.add(history.getTask().getId());
        }

        List<TaskStatusHistory> statusHistory = taskIds.isEmpty()
                ? List.of()
                : taskStatusHistoryRepository
                .findByTaskIdInOrderByChangedAtAsc(
                        new ArrayList<>(taskIds));

        Map<Long, List<TaskStatusHistory>> historyByTask =
                new LinkedHashMap<>();

        for (TaskStatusHistory history : statusHistory) {
            Long taskId = history.getTask().getId();

            historyByTask.computeIfAbsent(
                    taskId,
                    key -> new ArrayList<>()
            ).add(history);
        }

        historyByTask.values().forEach(
                histories -> histories.sort(
                        Comparator.comparing(TaskStatusHistory::getChangedAt)
                )
        );

        ZoneId zone = ZoneId.systemDefault();

        List<Map<String, Object>> dailyData = new ArrayList<>();

        long initialTasks = 0;

        for (SprintTaskHistory history : membershipHistory) {
            Instant sprintStart = startDate.atStartOfDay(zone).toInstant();

            if (!history.getAddedAt().isAfter(sprintStart)
                    && (history.getRemovedAt() == null
                    || history.getRemovedAt().isAfter(sprintStart))) {
                initialTasks++;
            }
        }

        long totalDays = endDate.toEpochDay() - startDate.toEpochDay();

        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {

            Instant cutoff = date.plusDays(1)
                    .atStartOfDay(zone)
                    .toInstant();

            long remainingTasks = 0;

            for (SprintTaskHistory membership : membershipHistory) {

                boolean added =
                        !membership.getAddedAt().isAfter(cutoff);

                boolean notRemoved =
                        membership.getRemovedAt() == null
                                || membership.getRemovedAt().isAfter(cutoff);

                if (!added || !notRemoved) {
                    continue;
                }

                Long taskId = membership.getTask().getId();

                List<TaskStatusHistory> taskHistory =
                        historyByTask.getOrDefault(taskId, List.of());

                TaskStatus latestStatus = null;

                for (TaskStatusHistory status : taskHistory) {

                    if (status.getChangedAt().isAfter(cutoff)) {
                        break;
                    }

                    latestStatus = status.getToStatus();
                }

                // A task counts as remaining unless its latest recorded
                // status at this date is DONE.
                if (latestStatus != TaskStatus.DONE) {
                    remainingTasks++;
                }
            }

            long elapsedDays =
                    date.toEpochDay() - startDate.toEpochDay();

            double idealRemaining = totalDays == 0
                    ? 0.0
                    : initialTasks
                    * (1.0 - ((double) elapsedDays / totalDays));

            Map<String, Object> point = new LinkedHashMap<>();

            point.put("date", date);
            point.put("remainingTasks", remainingTasks);
            point.put(
                    "idealRemainingTasks",
                    Math.round(idealRemaining * 100.0) / 100.0
            );

            dailyData.add(point);
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("sprintId", sprint.getId());
        result.put("sprintName", sprint.getName());
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        result.put("initialTasks", initialTasks);
        result.put("dailyData", dailyData);

        return result;
    }

    // GET AUTHORIZED USER
    private User getAuthorizedUser(
            Long organizationId,
            String email) {

        return organizationRepository.findById(organizationId)
                .map(org -> org.getCreatedBy())
                .filter(owner -> owner.getEmail().equals(email))
                .orElseGet(() -> memberRepository
                        .findByOrganizationIdAndUserEmail(
                                organizationId, email)
                        .map(member -> member.getUser())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "You are not a member of this organization"
                        )));
    }

    // GET AND VALIDATE SPRINT
    private Sprint getAuthorizedSprint(
            Long organizationId,
            Long projectId,
            Long sprintId) {

        Sprint sprint = sprintRepository
                .findByIdAndProjectId(sprintId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Sprint not found"
                ));

        if (!sprint.getProject().getOrganization().getId()
                .equals(organizationId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sprint not found in this organization"
            );
        }

        return sprint;
    }
}
