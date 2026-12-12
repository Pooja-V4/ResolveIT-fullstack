package com.workdesk.dto.response;

/**
 * Lookup response DTO for a ticket category.
 */
public record CategoryResponse(
        Long categoryId,
        String categoryName
) {
}
