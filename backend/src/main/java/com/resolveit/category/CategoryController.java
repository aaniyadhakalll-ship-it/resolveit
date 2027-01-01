package com.resolveit.category;

import com.resolveit.category.dto.CategoryResponse;
import com.resolveit.category.dto.CreateCategoryRequest;
import com.resolveit.category.dto.UpdateCategoryRequest;
import com.resolveit.user.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final CurrentUserService currentUserService;

    public CategoryController(CategoryService categoryService, CurrentUserService currentUserService) {
        this.categoryService = categoryService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/api/categories")
    @Operation(summary = "Active categories (for the ticket form)")
    public List<CategoryResponse> listActive() {
        return categoryService.listActive();
    }

    @GetMapping("/api/admin/categories")
    @Operation(summary = "All categories, including inactive (admin)")
    public List<CategoryResponse> listAll() {
        return categoryService.listAll(currentUserService.require());
    }

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a category (admin)")
    public CategoryResponse create(@Valid @RequestBody CreateCategoryRequest request) {
        return categoryService.create(request, currentUserService.require());
    }

    @PatchMapping("/api/admin/categories/{id}")
    @Operation(summary = "Rename, re-describe, change kind, or (de)activate a category (admin)")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCategoryRequest request) {
        return categoryService.update(id, request, currentUserService.require());
    }
}
