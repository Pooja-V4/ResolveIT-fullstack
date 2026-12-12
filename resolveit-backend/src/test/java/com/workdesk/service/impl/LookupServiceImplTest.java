package com.workdesk.service.impl;

import com.workdesk.dto.request.CategoryRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.enums.Role;
import com.workdesk.exception.DuplicateResourceException;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.ResourceConflictException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.LookupMapper;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusRepository;
import com.workdesk.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LookupServiceImplTest {

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private PriorityRepository priorityRepository;

    @Mock
    private TicketStatusRepository statusRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CurrentUserService currentUserService;

    private LookupServiceImpl lookupService;

    private Employee admin;
    private Employee employee;

    @BeforeEach
    void setUp() {
        lookupService = new LookupServiceImpl(
                categoryRepository,
                priorityRepository,
                statusRepository,
                ticketRepository,
                new LookupMapper(),
                currentUserService
        );
        admin = new Employee("Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true);
        admin.setEmployeeId(1L);
        employee = new Employee("Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE, true);
        employee.setEmployeeId(10L);
    }

    @Test
    void getAllLookups_shouldReturnMappedCategoriesPrioritiesAndStatuses() {
        when(currentUserService.getCurrentEmployee()).thenReturn(employee);
        TicketCategory cat = new TicketCategory("NETWORK");
        cat.setCategoryId(3L);
        Priority pri = new Priority("HIGH");
        pri.setPriorityId(3L);
        TicketStatus st = new TicketStatus("OPEN");
        st.setStatusId(1L);

        when(categoryRepository.findAllByOrderByCategoryNameAsc()).thenReturn(List.of(cat));
        when(priorityRepository.findAllByOrderByPriorityIdAsc()).thenReturn(List.of(pri));
        when(statusRepository.findAllByOrderByStatusIdAsc()).thenReturn(List.of(st));

        assertThat(lookupService.getAllCategories()).containsExactly(new CategoryResponse(3L, "NETWORK"));
        assertThat(lookupService.getAllPriorities()).containsExactly(new PriorityResponse(3L, "HIGH"));
        assertThat(lookupService.getAllTicketStatuses()).containsExactly(new TicketStatusResponse(1L, "OPEN"));
    }

    @Test
    void createAndUpdateCategory_shouldNormalizeUppercaseAndRejectDuplicatesOrNonAdmin() {
        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(categoryRepository.existsByCategoryNameIgnoreCase("SECURITY")).thenReturn(false);
        when(categoryRepository.save(any(TicketCategory.class))).thenAnswer(inv -> {
            TicketCategory saved = inv.getArgument(0);
            saved.setCategoryId(5L);
            return saved;
        });

        CategoryResponse created = lookupService.createCategory(new CategoryRequest("  security "));
        assertThat(created).isEqualTo(new CategoryResponse(5L, "SECURITY"));

        when(categoryRepository.existsByCategoryNameIgnoreCase("SECURITY")).thenReturn(true);
        assertThatThrownBy(() -> lookupService.createCategory(new CategoryRequest("security")))
                .isInstanceOf(DuplicateResourceException.class);

        TicketCategory existing = new TicketCategory("SECURITY");
        existing.setCategoryId(5L);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot("HARDWARE", 5L)).thenReturn(true);
        assertThatThrownBy(() -> lookupService.updateCategory(5L, new CategoryRequest("hardware")))
                .isInstanceOf(DuplicateResourceException.class);

        when(currentUserService.requireAdmin()).thenThrow(new ForbiddenException("Admin required"));
        assertThatThrownBy(() -> lookupService.createCategory(new CategoryRequest("CLOUD")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteCategory_shouldBlockWhenReferencedByTicketsAndDeleteWhenUnused() {
        TicketCategory cat = new TicketCategory("OTHER");
        cat.setCategoryId(4L);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(cat));
        when(ticketRepository.existsByCategoryCategoryId(4L)).thenReturn(true);

        assertThatThrownBy(() -> lookupService.deleteCategory(4L))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("referenced by existing tickets");
        verify(categoryRepository, never()).delete(any());

        when(ticketRepository.existsByCategoryCategoryId(4L)).thenReturn(false);
        lookupService.deleteCategory(4L);
        verify(categoryRepository).delete(cat);

        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> lookupService.deleteCategory(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
