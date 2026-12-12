package com.workdesk.controller;

import com.workdesk.dto.request.CategoryRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.service.LookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for listing and administering ticket categories under {@code /api/v1/categories}.
 */
@RestController
@RequestMapping("/api/v1/categories")
@Validated
@Tag(name = "Categories", description = "PostgreSQL-backed ticket category lookup and admin management")
public class CategoryController {

    private final LookupService lookupService;

    public CategoryController(LookupService lookupService) {
        this.lookupService = lookupService;
    }

    @Operation(summary = "List categories")
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAllCategories() {
        return ResponseEntity.ok(lookupService.getAllCategories());
    }

    @Operation(summary = "Create category (ADMIN only)")
    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lookupService.createCategory(request));
    }

    @Operation(summary = "Update category (ADMIN only)")
    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable @Positive(message = "Category ID must be positive") Long id,
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(lookupService.updateCategory(id, request));
    }

    @Operation(summary = "Delete category (ADMIN only; blocked if referenced)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable @Positive(message = "Category ID must be positive") Long id) {
        lookupService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}
