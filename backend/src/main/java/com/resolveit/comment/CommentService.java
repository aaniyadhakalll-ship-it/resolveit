package com.resolveit.comment;

import com.resolveit.comment.dto.CommentResponse;
import com.resolveit.comment.dto.CreateCommentRequest;
import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.incident.Incident;
import com.resolveit.incident.IncidentService;
import com.resolveit.incident.IncidentStatus;
import com.resolveit.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Public comments and internal notes (FR-24, FR-30).
 *
 * <p>The "employees never see internal notes" rule is enforced here by asking the database for
 * public comments only. The internal notes never leave the database for an employee's request,
 * so no frontend bug could ever show them.
 */
@Service
public class CommentService {

    private final IncidentCommentRepository commentRepository;
    private final IncidentService incidentService;
    private final Clock clock;

    public CommentService(IncidentCommentRepository commentRepository, IncidentService incidentService, Clock clock) {
        this.commentRepository = commentRepository;
        this.incidentService = incidentService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long incidentId, User actor) {
        incidentService.requireVisible(incidentId, actor);
        List<IncidentComment> comments = actor.isStaff()
                ? commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
                : commentRepository.findByIncidentIdAndInternalFalseOrderByCreatedAtAscIdAsc(incidentId);
        return comments.stream().map(CommentResponse::from).toList();
    }

    @Transactional
    public CommentResponse add(Long incidentId, CreateCommentRequest request, User actor) {
        Incident incident = incidentService.requireVisible(incidentId, actor);
        if (request.internal() && !actor.isStaff()) {
            throw new ForbiddenException("Only IT staff can write internal notes");
        }
        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new ConflictException("Closed tickets can't receive new comments. Please open a new ticket.");
        }
        IncidentComment saved = commentRepository.save(
                new IncidentComment(incident, actor, request.body(), request.internal(), Instant.now(clock)));
        return CommentResponse.from(saved);
    }
}
