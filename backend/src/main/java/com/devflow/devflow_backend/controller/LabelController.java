
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.LabelRequest;
import com.devflow.devflow_backend.dto.LabelResponse;
import com.devflow.devflow_backend.service.LabelService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{organizationId}/projects/{projectId}/labels")
public class LabelController {

    private final LabelService labelService;

    public LabelController(LabelService labelService) {
        this.labelService = labelService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabelResponse createLabel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @RequestBody LabelRequest request,
            Authentication authentication) {

        return labelService.createLabel(
                organizationId,
                projectId,
                request.name(),
                request.color(),
                authentication.getName()
        );
    }

    @GetMapping
    public List<LabelResponse> getLabels(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        return labelService.getLabels(
                organizationId,
                projectId,
                authentication.getName()
        );
    }

    @PutMapping("/{labelId}")
    public LabelResponse updateLabel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long labelId,
            @RequestBody LabelRequest request,
            Authentication authentication) {

        return labelService.updateLabel(
                organizationId,
                projectId,
                labelId,
                request.name(),
                request.color(),
                authentication.getName()
        );
    }

    @DeleteMapping("/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLabel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long labelId,
            Authentication authentication) {

        labelService.deleteLabel(
                organizationId,
                projectId,
                labelId,
                authentication.getName()
        );
    }
}
