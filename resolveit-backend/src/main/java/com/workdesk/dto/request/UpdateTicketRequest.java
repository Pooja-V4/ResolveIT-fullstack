package com.workdesk.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating editable ticket fields.
 */
public record UpdateTicketRequest(
        @NotBlank(message = "Ticket title is required")
        @Size(max = 150, message = "Ticket title must not exceed 150 characters")
        String title,

        @NotBlank(message = "Ticket description is required")
        @Size(max = 5000, message = "Ticket description must not exceed 5000 characters")
        String description,

        @NotNull(message = "Category ID is required")
        @Positive(message = "Category ID must be positive")
        Long categoryId,

        @NotNull(message = "Priority ID is required")
        @Positive(message = "Priority ID must be positive")
        Long priorityId
) {
}
