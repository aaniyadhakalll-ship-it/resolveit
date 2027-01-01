package com.resolveit.comment.dto;

import com.resolveit.comment.IncidentComment;
import com.resolveit.user.dto.UserSummary;

import java.time.Instant;

public record CommentResponse(Long id, UserSummary author, String body, boolean internal, Instant createdAt) {

    public static CommentResponse from(IncidentComment c) {
        return new CommentResponse(c.getId(), UserSummary.of(c.getAuthor()), c.getBody(), c.isInternal(),
                c.getCreatedAt());
    }
}
