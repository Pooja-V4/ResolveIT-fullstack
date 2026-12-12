package com.workdesk.service.impl;

import com.workdesk.dto.request.CategoryRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.entity.TicketCategory;
import com.workdesk.exception.DuplicateResourceException;
import com.workdesk.exception.ResourceConflictException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.LookupMapper;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.service.LookupService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Business logic for PostgreSQL-backed lookup tables ({@code ticket_categories},
 * {@code priorities}, and {@code ticket_statuses}).
 */
@Service
@Transactional(readOnly = true)
public class LookupServiceImpl implements LookupService {

    private final TicketCategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final TicketStatusRepository statusRepository;
    private final TicketRepository ticketRepository;
    private final LookupMapper lookupMapper;
    private final CurrentUserService currentUserService;

    public LookupServiceImpl(TicketCategoryRepository categoryRepository,
                             PriorityRepository priorityRepository,
                             TicketStatusRepository statusRepository,
                             TicketRepository ticketRepository,
                             LookupMapper lookupMapper,
                             CurrentUserService currentUserService) {
        this.categoryRepository = categoryRepository;
        this.priorityRepository = priorityRepository;
        this.statusRepository = statusRepository;
        this.ticketRepository = ticketRepository;
        this.lookupMapper = lookupMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    public List<CategoryResponse> getAllCategories() {
        currentUserService.getCurrentEmployee();
        return categoryRepository.findAllByOrderByCategoryNameAsc()
                .stream()
                .map(lookupMapper::toCategoryResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        currentUserService.requireAdmin();
        String normalizedName = request.categoryName().trim().toUpperCase(Locale.ROOT);

        if (categoryRepository.existsByCategoryNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category '" + normalizedName + "' already exists");
        }

        TicketCategory saved = categoryRepository.save(new TicketCategory(normalizedName));
        return lookupMapper.toCategoryResponse(saved);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest request) {
        currentUserService.requireAdmin();
        TicketCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        String normalizedName = request.categoryName().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(normalizedName, categoryId)) {
            throw new DuplicateResourceException("Category '" + normalizedName + "' already exists");
        }

        category.setCategoryName(normalizedName);
        return lookupMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategory(Long categoryId) {
        currentUserService.requireAdmin();
        TicketCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        if (ticketRepository.existsByCategoryCategoryId(categoryId)) {
            throw new ResourceConflictException(
                    "Category '" + category.getCategoryName() + "' cannot be deleted because it is referenced by existing tickets"
            );
        }

        categoryRepository.delete(category);
    }

    @Override
    public List<PriorityResponse> getAllPriorities() {
        currentUserService.getCurrentEmployee();
        return priorityRepository.findAllByOrderByPriorityIdAsc()
                .stream()
                .map(lookupMapper::toPriorityResponse)
                .toList();
    }

    @Override
    public List<TicketStatusResponse> getAllTicketStatuses() {
        currentUserService.getCurrentEmployee();
        return statusRepository.findAllByOrderByStatusIdAsc()
                .stream()
                .map(lookupMapper::toStatusResponse)
                .toList();
    }
}
