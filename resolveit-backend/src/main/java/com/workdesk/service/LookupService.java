package com.workdesk.service;

import com.workdesk.dto.request.CategoryRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketStatusResponse;

import java.util.List;

/**
 * Service interface for retrieving and administering ticket lookup tables
 * (categories, priorities, and ticket statuses).
 */
public interface LookupService {

    List<CategoryResponse> getAllCategories();

    CategoryResponse createCategory(CategoryRequest request);

    CategoryResponse updateCategory(Long categoryId, CategoryRequest request);

    void deleteCategory(Long categoryId);

    List<PriorityResponse> getAllPriorities();

    List<TicketStatusResponse> getAllTicketStatuses();
}
