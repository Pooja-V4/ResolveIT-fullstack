package com.workdesk.repository;

import com.workdesk.entity.TicketAssignmentHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for immutable {@link TicketAssignmentHistory} records.
 */
public interface TicketAssignmentHistoryRepository extends JpaRepository<TicketAssignmentHistory, Long> {

    @EntityGraph(attributePaths = {"previousAgent", "newAgent", "changedByEmployee"})
    List<TicketAssignmentHistory> findByTicketTicketIdOrderByChangedAtAscAssignmentHistoryIdAsc(Long ticketId);

    boolean existsByTicketTicketId(Long ticketId);

    boolean existsByChangedByEmployeeEmployeeId(Long employeeId);

    boolean existsByPreviousAgentEmployeeIdOrNewAgentEmployeeId(Long previousAgentId, Long newAgentId);
}
