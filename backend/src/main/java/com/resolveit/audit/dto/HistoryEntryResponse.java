package com.resolveit.audit.dto;

import com.resolveit.audit.HistoryEventType;
import com.resolveit.audit.IncidentHistory;
import com.resolveit.user.dto.UserSummary;

import java.time.Instant;

public record HistoryEntryResponse(
        Long id,
        HistoryEventType eventType,
        String fieldName,
        String oldValue,
        String newValue,
        String reason,
        boolean internal,
        UserSummary actor,
        Instant createdAt) {

    public static HistoryEntryResponse from(IncidentHistory h) {
        return new HistoryEntryResponse(h.getId(), h.getEventType(), h.getFieldName(), h.getOldValue(),
                h.getNewValue(), h.getReason(), h.isInternal(), UserSummary.of(h.getActor()), h.getCreatedAt());
    }
}
