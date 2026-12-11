
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.LabelResponse;
import com.devflow.devflow_backend.service.TaskLabelService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/tasks/{taskId}/labels"
)
public class TaskLabelController {

    private final TaskLabelService taskLabelService;

    public TaskLabelController(TaskLabelService taskLabelService) {
        this.taskLabelService = taskLabelService;
    }

    // ASSIGN LABEL TO TASK
    @PostMapping("/{labelId}")
    public List<LabelResponse> assignLabel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long labelId,
            Authentication authentication) {

        return taskLabelService.assignLabel(
                organizationId,
                projectId,
                taskId,
                labelId,
                authentication.getName()
        );
    }

    // REMOVE LABEL FROM TASK
    @DeleteMapping("/{labelId}")
    @ResponseStatus(HttpStatus.OK)
    public List<LabelResponse> removeLabel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long labelId,
            Authentication authentication) {

        return taskLabelService.removeLabel(
                organizationId,
                projectId,
                taskId,
                labelId,
                authentication.getName()
        );
    }

    // GET TASK LABELS
    @GetMapping
    public List<LabelResponse> getTaskLabels(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication) {

        return taskLabelService.getTaskLabels(
                organizationId,
                projectId,
                taskId,
                authentication.getName()
        );
    }
}
