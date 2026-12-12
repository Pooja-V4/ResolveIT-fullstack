package com.workdesk.repository;

import com.workdesk.entity.Ticket;
import com.workdesk.repository.projection.GroupCountProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Ticket} entities, supporting
 * dynamic specifications, pagination, entity graphs, and dashboard aggregations.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"employee", "assignedToEmployee", "category", "priority", "status"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "assignedToEmployee", "category", "priority", "status"})
    Optional<Ticket> findWithDetailsByTicketId(Long ticketId);

    @EntityGraph(attributePaths = {"employee", "assignedToEmployee", "category", "priority", "status"})
    Page<Ticket> findByAssignedToEmployeeEmployeeId(Long agentId, Pageable pageable);

    boolean existsByEmployeeEmployeeId(Long employeeId);

    boolean existsByAssignedToEmployeeEmployeeId(Long employeeId);

    boolean existsByCategoryCategoryId(Long categoryId);

    boolean existsByPriorityPriorityId(Long priorityId);

    boolean existsByStatusStatusId(Long statusId);

    long countByEmployeeEmployeeId(Long employeeId);

    long countByAssignedToEmployeeEmployeeId(Long employeeId);

    long countByPriorityPriorityNameIgnoreCase(String priorityName);

    long countByEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(Long employeeId, String priorityName);

    long countByAssignedToEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(Long employeeId, String priorityName);

    @Query("SELECT t.status.statusName AS name, COUNT(t) AS count FROM Ticket t GROUP BY t.status.statusName")
    List<GroupCountProjection> countAllGroupedByStatus();

    @Query("SELECT t.status.statusName AS name, COUNT(t) AS count FROM Ticket t WHERE t.employee.employeeId = :employeeId GROUP BY t.status.statusName")
    List<GroupCountProjection> countByCreatorGroupedByStatus(@Param("employeeId") Long employeeId);

    @Query("SELECT t.status.statusName AS name, COUNT(t) AS count FROM Ticket t WHERE t.assignedToEmployee.employeeId = :agentId GROUP BY t.status.statusName")
    List<GroupCountProjection> countByAssigneeGroupedByStatus(@Param("agentId") Long agentId);

    @Query("SELECT t.priority.priorityName AS name, COUNT(t) AS count FROM Ticket t GROUP BY t.priority.priorityName")
    List<GroupCountProjection> countAllGroupedByPriority();

    @Query("SELECT t.priority.priorityName AS name, COUNT(t) AS count FROM Ticket t WHERE t.employee.employeeId = :employeeId GROUP BY t.priority.priorityName")
    List<GroupCountProjection> countByCreatorGroupedByPriority(@Param("employeeId") Long employeeId);

    @Query("SELECT t.priority.priorityName AS name, COUNT(t) AS count FROM Ticket t WHERE t.assignedToEmployee.employeeId = :agentId GROUP BY t.priority.priorityName")
    List<GroupCountProjection> countByAssigneeGroupedByPriority(@Param("agentId") Long agentId);

    @Query("SELECT t.category.categoryName AS name, COUNT(t) AS count FROM Ticket t GROUP BY t.category.categoryName")
    List<GroupCountProjection> countAllGroupedByCategory();

    @Query("SELECT t.category.categoryName AS name, COUNT(t) AS count FROM Ticket t WHERE t.employee.employeeId = :employeeId GROUP BY t.category.categoryName")
    List<GroupCountProjection> countByCreatorGroupedByCategory(@Param("employeeId") Long employeeId);

    @Query("SELECT t.category.categoryName AS name, COUNT(t) AS count FROM Ticket t WHERE t.assignedToEmployee.employeeId = :agentId GROUP BY t.category.categoryName")
    List<GroupCountProjection> countByAssigneeGroupedByCategory(@Param("agentId") Long agentId);
}
