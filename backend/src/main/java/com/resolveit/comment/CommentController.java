package com.resolveit.comment;

import com.resolveit.comment.dto.CommentResponse;
import com.resolveit.comment.dto.CreateCommentRequest;
import com.resolveit.user.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/incidents/{incidentId}/comments")
@Tag(name = "Comments")
public class CommentController {

    private final CommentService commentService;
    private final CurrentUserService currentUserService;

    public CommentController(CommentService commentService, CurrentUserService currentUserService) {
        this.commentService = commentService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "Comments on a ticket. Employees get public comments only.")
    public List<CommentResponse> list(@PathVariable Long incidentId) {
        return commentService.list(incidentId, currentUserService.require());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment, or an internal note (staff only)")
    public CommentResponse add(@PathVariable Long incidentId, @Valid @RequestBody CreateCommentRequest request) {
        return commentService.add(incidentId, request, currentUserService.require());
    }
}
