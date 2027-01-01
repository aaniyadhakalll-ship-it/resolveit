package com.resolveit.incident;

import com.resolveit.audit.AuditService;
import com.resolveit.audit.HistoryEventType;
import com.resolveit.audit.dto.HistoryEntryResponse;
import com.resolveit.category.IncidentCategory;
import com.resolveit.category.IncidentCategoryRepository;
import com.resolveit.classification.Classification;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.classification.PriorityClassifier;
import com.resolveit.common.dto.PageResponse;
import com.resolveit.common.exception.BadRequestException;
import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.common.exception.NotFoundException;
import com.resolveit.incident.dto.AssignRequest;
import com.resolveit.incident.dto.ChangePriorityRequest;
import com.resolveit.incident.dto.ChangeStatusRequest;
import com.resolveit.incident.dto.CreateIncidentRequest;
import com.resolveit.incident.dto.IncidentDetailResponse;
import com.resolveit.incident.dto.IncidentSearchCriteria;
import com.resolveit.incident.dto.IncidentSummaryResponse;
import com.resolveit.user.User;
import com.resolveit.user.UserRepository;
import com.resolveit.user.dto.UserSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static com.resolveit.incident.IncidentSpecifications.assignedTo;
import static com.resolveit.incident.IncidentSpecifications.hasPriority;
import static com.resolveit.incident.IncidentSpecifications.hasStatus;
import static com.resolveit.incident.IncidentSpecifications.inCategory;
import static com.resolveit.incident.IncidentSpecifications.inQueueOf;
import static com.resolveit.incident.IncidentSpecifications.isActive;
import static com.resolveit.incident.IncidentSpecifications.reportedBy;
import static com.resolveit.incident.IncidentSpecifications.textContains;
import static com.resolveit.incident.IncidentSpecifications.unassigned;

/**
 * The heart of the app: creating and managing tickets.
 *
 * <p>Every public method takes the acting {@link User} as a parameter, rather than looking it up
 * itself. That keeps the service free of HTTP/security details and makes it easy to unit-test:
 * a test just passes in an employee or an agent object.
 *
 * <p>{@code @Transactional} means everything inside the method happens in one database
 * transaction: if anything throws, every change in that method is rolled back. So a status
 * change is never saved without its audit entry, or the other way round.
 */
@Service
public class IncidentService {

    private static final int MAX_PAGE_SIZE = 100;

    private final IncidentRepository incidentRepository;
    private final IncidentCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final PriorityClassifier classifier;
    private final StatusTransitionPolicy transitionPolicy;
    private final AuditService auditService;
    private final Clock clock;

    public IncidentService(IncidentRepository incidentRepository,
                           IncidentCategoryRepository categoryRepository,
                           UserRepository userRepository,
                           PriorityClassifier classifier,
                           StatusTransitionPolicy transitionPolicy,
                           AuditService auditService,
                           Clock clock) {
        this.incidentRepository = incidentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.classifier = classifier;
        this.transitionPolicy = transitionPolicy;
        this.auditService = auditService;
        this.clock = clock;
    }

    // ============================================================ create (FR-10..14)

    @Transactional
    public IncidentDetailResponse create(CreateIncidentRequest request, User actor) {
        IncidentCategory category = categoryRepository.findById(request.categoryId())
                .filter(IncidentCategory::isActive)
                .orElseThrow(() -> new BadRequestException("Unknown or inactive category"));

        Classification classification = classifier.classify(new IncidentFacts(
                category.getKind(), request.severity(), request.impactScope(),
                request.title(), request.description()));

        Instant now = Instant.now(clock);
        Incident incident = incidentRepository.save(new Incident(
                request.title(), request.description(), category, request.severity(), request.impactScope(),
                actor, classification.priority(), classification.ruleId(), now));

        auditService.record(incident, actor, HistoryEventType.CREATED, "priority", null,
                classification.priority().name(), "Priority suggested by rule " + classification.ruleId(), false);
        return toDetail(incident, actor);
    }

    // ============================================================ read (FR-15, 16, 20)

    @Transactional(readOnly = true)
    public PageResponse<IncidentSummaryResponse> search(IncidentSearchCriteria criteria, int page, int size,
                                                        String sort, User actor) {
        List<Specification<Incident>> filters = new ArrayList<>();

        if (!actor.isStaff() || criteria.reportedByMe()) {
            filters.add(reportedBy(actor.getId())); // employees only ever see their own tickets (FR-16)
        }
        if (actor.isStaff()) {
            if (criteria.queue()) {
                filters.add(inQueueOf(actor.getId()));
            }
            if (criteria.unassigned()) {
                filters.add(unassigned());
            }
            if (criteria.assigneeId() != null) {
                filters.add(assignedTo(criteria.assigneeId()));
            }
        }
        if (criteria.status() != null) {
            filters.add(hasStatus(criteria.status()));
        } else if (criteria.activeOnly()) {
            filters.add(isActive());
        }
        if (criteria.priority() != null) {
            filters.add(hasPriority(criteria.priority()));
        }
        if (criteria.categoryId() != null) {
            filters.add(inCategory(criteria.categoryId()));
        }
        if (criteria.q() != null && !criteria.q().isBlank()) {
            filters.add(textContains(criteria.q()));
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), toSort(sort));
        Page<Incident> result = incidentRepository.findAll(Specification.allOf(filters), pageable);
        return PageResponse.from(result, IncidentService::toSummary);
    }

    @Transactional(readOnly = true)
    public IncidentDetailResponse get(Long id, User actor) {
        return toDetail(requireVisible(id, actor), actor);
    }

    @Transactional(readOnly = true)
    public List<HistoryEntryResponse> history(Long id, User actor) {
        requireVisible(id, actor);
        return auditService.entriesFor(id, actor.isStaff()).stream()
                .map(HistoryEntryResponse::from)
                .toList();
    }

    /**
     * Loads a ticket if this person may see it. Employees asking for someone else's ticket get the
     * same 404 as for a ticket that doesn't exist, so they can't even learn that it exists.
     * Used by other services too (e.g. comments), always inside their transaction.
     */
    public Incident requireVisible(Long id, User actor) {
        Incident incident = incidentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
        if (!actor.isStaff() && !incident.isReportedBy(actor)) {
            throw new NotFoundException("Ticket not found");
        }
        return incident;
    }

    // ============================================================ status (FR-22, 25, 31)

    @Transactional
    public IncidentDetailResponse changeStatus(Long id, ChangeStatusRequest request, User actor) {
        Incident incident = requireVisible(id, actor);
        IncidentStatus from = incident.getStatus();
        IncidentStatus to = request.status();

        StatusTransitionPolicy.TransitionRule rule =
                transitionPolicy.check(from, to, actor.isStaff(), incident.isReportedBy(actor));

        String reason = trimToNull(request.reason());
        if (rule.reasonRequired() && reason == null) {
            throw new BadRequestException("A reason is required for this status change");
        }

        Instant now = Instant.now(clock);
        if (rule.resolutionNoteRequired()) {
            String note = trimToNull(request.resolutionNote());
            if (note == null) {
                throw new BadRequestException("A resolution note explaining the fix is required to resolve a ticket");
            }
            incident.recordResolutionNote(note, now);
            auditService.record(incident, actor, HistoryEventType.RESOLUTION_ADDED, "resolutionNote",
                    null, note, null, false);
        }

        // An agent who starts work on an unassigned ticket takes ownership of it.
        if (from == IncidentStatus.OPEN && to == IncidentStatus.IN_PROGRESS && incident.getAssignee() == null) {
            incident.assignTo(actor, now);
            auditService.record(incident, actor, HistoryEventType.ASSIGNMENT_CHANGED, "assignee",
                    null, actor.getFullName(), "Assigned automatically when work started", false);
        }

        incident.moveTo(to, now);
        auditService.record(incident, actor, HistoryEventType.STATUS_CHANGED, "status",
                from.name(), to.name(), reason, false);
        return toDetail(incident, actor);
    }

    // ============================================================ priority (FR-23)

    @Transactional
    public IncidentDetailResponse changePriority(Long id, ChangePriorityRequest request, User actor) {
        requireStaff(actor, "Only IT staff can change priority");
        Incident incident = requireVisible(id, actor);
        requireNotClosed(incident);
        Priority old = incident.getPriority();
        if (old == request.priority()) {
            throw new ConflictException("The ticket already has priority " + old);
        }
        incident.changePriorityManually(request.priority(), Instant.now(clock));
        // Priority changes are internal: employees see the current priority, not the debate.
        auditService.record(incident, actor, HistoryEventType.PRIORITY_CHANGED, "priority",
                old.name(), request.priority().name(), request.reason(), true);
        return toDetail(incident, actor);
    }

    // ============================================================ assignment (FR-21)

    @Transactional
    public IncidentDetailResponse assign(Long id, AssignRequest request, User actor) {
        requireStaff(actor, "Only IT staff can assign tickets");
        Incident incident = requireVisible(id, actor);
        requireNotClosed(incident);

        User newAssignee = null;
        if (request.assigneeId() != null) {
            newAssignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new BadRequestException("Assignee not found"));
            if (!newAssignee.isActive() || !newAssignee.isStaff()) {
                throw new BadRequestException("Tickets can only be assigned to active agents or admins");
            }
        }

        User old = incident.getAssignee();
        boolean unchanged = (old == null && newAssignee == null) || (old != null && old.sameAs(newAssignee));
        if (unchanged) {
            throw new ConflictException(newAssignee == null
                    ? "The ticket is already unassigned"
                    : "The ticket is already assigned to " + newAssignee.getFullName());
        }

        incident.assignTo(newAssignee, Instant.now(clock));
        auditService.record(incident, actor, HistoryEventType.ASSIGNMENT_CHANGED, "assignee",
                old == null ? null : old.getFullName(),
                newAssignee == null ? null : newAssignee.getFullName(),
                null, false);
        return toDetail(incident, actor);
    }

    // ============================================================ helpers

    private static void requireStaff(User actor, String message) {
        if (!actor.isStaff()) {
            throw new ForbiddenException(message);
        }
    }

    private static void requireNotClosed(Incident incident) {
        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new ConflictException("Closed tickets can't be changed");
        }
    }

    /** Only a fixed set of sort options, so users can't sort by arbitrary (or hidden) fields. */
    static Sort toSort(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sort) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "priority" -> Sort.by(Sort.Order.asc("priorityRank"), Sort.Order.asc("createdAt"));
            case "updated" -> Sort.by(Sort.Direction.DESC, "updatedAt");
            default -> Sort.by(Sort.Direction.DESC, "createdAt"); // "newest"
        };
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static IncidentSummaryResponse toSummary(Incident i) {
        return new IncidentSummaryResponse(i.getId(), i.getTitle(), i.getStatus(), i.getPriority(),
                i.getSeverity(), i.getImpactScope(), i.getCategory().getName(),
                UserSummary.of(i.getReporter()), UserSummary.of(i.getAssignee()),
                i.getCreatedAt(), i.getUpdatedAt());
    }

    private IncidentDetailResponse toDetail(Incident i, User actor) {
        boolean staff = actor.isStaff();
        boolean reporter = i.isReportedBy(actor);
        boolean notClosed = i.getStatus() != IncidentStatus.CLOSED;

        var permissions = new IncidentDetailResponse.Permissions(
                notClosed && (staff || reporter),
                notClosed && staff,
                notClosed && staff,
                notClosed && staff);

        return new IncidentDetailResponse(
                i.getId(), i.getTitle(), i.getDescription(), i.getStatus(), i.getPriority(),
                i.getPrioritySource(),
                staff ? i.getEnginePriority() : null,
                staff ? i.getClassificationRule() : null,
                i.getSeverity(), i.getImpactScope(),
                i.getCategory().getId(), i.getCategory().getName(),
                UserSummary.of(i.getReporter()), UserSummary.of(i.getAssignee()),
                i.getResolutionNote(),
                i.getCreatedAt(), i.getUpdatedAt(), i.getResolvedAt(), i.getClosedAt(),
                transitionPolicy.allowedTargets(i.getStatus(), staff, reporter),
                permissions);
    }
}
