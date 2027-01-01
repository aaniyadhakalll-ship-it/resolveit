package com.resolveit.category.dto;

import com.resolveit.category.CategoryKind;
import jakarta.validation.constraints.Size;

/** Partial update: any field left null is not changed. */
public record UpdateCategoryRequest(
        @Size(min = 1, max = 50) String name,
        @Size(max = 255) String description,
        CategoryKind kind,
        Boolean active) {
}
