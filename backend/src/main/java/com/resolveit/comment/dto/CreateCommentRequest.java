package com.resolveit.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/incidents/{id}/comments. {@code internal: true} is only allowed for staff. */
public record CreateCommentRequest(@NotBlank @Size(max = 5000) String body, boolean internal) {
}
