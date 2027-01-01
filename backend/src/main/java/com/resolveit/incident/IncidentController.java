package com.resolveit.incident;

import com.resolveit.audit.dto.HistoryEntryResponse;
import com.resolveit.common.dto.PageResponse;
import com.resolveit.incident.dto.AssignRequest;
import com.resolveit.incident.dto.ChangePriorityRequest;
import com.resolveit.incident.dto.ChangeStatusRequest;
import com.resolveit.incident.dto.CreateIncidentRequest;
import com.resolveit.incident.dto.IncidentDetailResponse;
import com.resolveit.incident.dto.IncidentSearchCriteria;
import com.resolveit.incident.dto.IncidentSummaryResponse;
import com.resolveit.user.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * HTTP endpoints for tickets. Each method: figure out who is asking, hand the work to
 * {@link IncidentService}, return the result. Permission checks happen in the service.
 */
@RestController
@RequestMapping("/api/incidents")
@Tag(name = "Incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final CurrentUserService currentUserService;

    public IncidentController(IncidentService incidentService, CurrentUserService currentUserService) {
        this.incidentService = incidentService;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @Operation(summary = "Submit a ticket; priority is set by the classification engine")
    public ResponseEntity<IncidentDetailResponse> create(@Valid @RequestBody CreateIncidentRequest request) {
        IncidentDetailResponse created = incidentService.create(request, currentUserService.require());
        // 201 Created + a Location header pointing at the new ticket: standard REST practice.
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Search tickets. Employees always get only their own.",
            description = "sort: newest (default) | oldest | priority | updated")
    public PageResponse<IncidentSummaryResponse> search(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(defaultValue = "false") boolean queue,
            @RequestParam(defaultValue = "false") boolean reportedByMe,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var criteria = new IncidentSearchCriteria(status, activeOnly, priority, categoryId, assigneeId, unassigned, queue,
                reportedByMe, q);
        return incidentService.search(criteria, page, size, sort, currentUserService.require());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ticket details, including what the caller is allowed to do next")
    public IncidentDetailResponse get(@PathVariable Long id) {
        return incidentService.get(id, currentUserService.require());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Move a ticket through its lifecycle")
    public IncidentDetailResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return incidentService.changeStatus(id, request, currentUserService.require());
    }

    @PatchMapping("/{id}/priority")
    @Operation(summary = "Override the priority (staff; reason required)")
    public IncidentDetailResponse changePriority(@PathVariable Long id,
                                                 @Valid @RequestBody ChangePriorityRequest request) {
        return incidentService.changePriority(id, request, currentUserService.require());
    }

    @PutMapping("/{id}/assignee")
    @Operation(summary = "Assign to an agent, or unassign with assigneeId: null (staff)")
    public IncidentDetailResponse assign(@PathVariable Long id, @RequestBody AssignRequest request) {
        return incidentService.assign(id, request, currentUserService.require());
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Audit trail. Employees don't see internal events.")
    public List<HistoryEntryResponse> history(@PathVariable Long id) {
        return incidentService.history(id, currentUserService.require());
    }
}
