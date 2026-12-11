
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.CommentRequest;
import com.devflow.devflow_backend.dto.CommentResponse;
import com.devflow.devflow_backend.service.TaskCommentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/tasks/{taskId}/comments"
)
public class TaskCommentController {

    private final TaskCommentService commentService;

    public TaskCommentController(TaskCommentService commentService) {
        this.commentService = commentService;
    }

    // ADD COMMENT
    @PostMapping
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal String email) {

        CommentResponse response = commentService.addComment(
                organizationId, projectId, taskId, request, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET ALL COMMENTS
    @GetMapping
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(commentService.getComments(
                organizationId, projectId, taskId, email));
    }

    // UPDATE COMMENT
    @PutMapping("/{commentId}")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(commentService.updateComment(
                organizationId, projectId, taskId,
                commentId, request, email));
    }

    // DELETE COMMENT
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal String email) {

        commentService.deleteComment(
                organizationId, projectId, taskId,
                commentId, email);

        return ResponseEntity.noContent().build();
    }
}
