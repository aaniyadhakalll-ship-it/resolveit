package com.resolveit.category.dto;

import com.resolveit.category.CategoryKind;
import com.resolveit.category.IncidentCategory;

public record CategoryResponse(Long id, String name, String description, CategoryKind kind, boolean active) {

    public static CategoryResponse from(IncidentCategory c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.getKind(), c.isActive());
    }
}
