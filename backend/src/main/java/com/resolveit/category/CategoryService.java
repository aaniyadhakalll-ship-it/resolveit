package com.resolveit.category;

import com.resolveit.category.dto.CategoryResponse;
import com.resolveit.category.dto.CreateCategoryRequest;
import com.resolveit.category.dto.UpdateCategoryRequest;
import com.resolveit.common.exception.BadRequestException;
import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.common.exception.NotFoundException;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Categories: everyone can list active ones; admins manage them (FR-11, FR-53). */
@Service
public class CategoryService {

    private final IncidentCategoryRepository repository;
    private final Clock clock;

    public CategoryService(IncidentCategoryRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return repository.findByActiveTrueOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll(User actor) {
        requireAdmin(actor);
        return repository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request, User actor) {
        requireAdmin(actor);
        if (repository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("A category with this name already exists");
        }
        IncidentCategory saved = repository.save(new IncidentCategory(
                request.name(), blankToNull(request.description()), request.kind(), Instant.now(clock)));
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest request, User actor) {
        requireAdmin(actor);
        IncidentCategory category = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
        if (request.name() != null) {
            String name = request.name().trim();
            if (name.isEmpty()) {
                throw new BadRequestException("Category name can't be blank");
            }
            if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
                throw new ConflictException("A category with this name already exists");
            }
            category.rename(name);
        }
        if (request.description() != null) {
            category.setDescription(blankToNull(request.description()));
        }
        if (request.kind() != null) {
            category.setKind(request.kind());
        }
        if (request.active() != null) {
            category.setActive(request.active()); // deactivate, never delete: old tickets still point here
        }
        return CategoryResponse.from(category);
    }

    private static void requireAdmin(User actor) {
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Administrator access required");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
