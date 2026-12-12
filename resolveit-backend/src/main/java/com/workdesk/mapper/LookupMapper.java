package com.workdesk.mapper;

import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.entity.Priority;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import org.springframework.stereotype.Component;

/**
 * Maps database lookup entities ({@link TicketCategory}, {@link Priority},
 * {@link TicketStatus}) to their response DTOs.
 */
@Component
public class LookupMapper {

    public CategoryResponse toCategoryResponse(TicketCategory category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(category.getCategoryId(), category.getCategoryName());
    }

    public PriorityResponse toPriorityResponse(Priority priority) {
        if (priority == null) {
            return null;
        }
        return new PriorityResponse(priority.getPriorityId(), priority.getPriorityName());
    }

    public TicketStatusResponse toStatusResponse(TicketStatus status) {
        if (status == null) {
            return null;
        }
        return new TicketStatusResponse(status.getStatusId(), status.getStatusName());
    }
}
