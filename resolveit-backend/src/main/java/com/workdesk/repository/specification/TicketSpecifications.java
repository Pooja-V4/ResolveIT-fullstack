package com.workdesk.repository.specification;

import com.workdesk.entity.Employee;
import com.workdesk.entity.Ticket;
import com.workdesk.enums.Role;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * JPA {@link Specification} builders for role-scoped ticket access and
 * dynamic search/filtering across status, priority, category, creator, assignee, and date range.
 */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> withRoleScope(Employee current) {
        return (root, query, cb) -> {
            if (current.getRole() == Role.ADMIN) {
                return cb.conjunction();
            }
            if (current.getRole() == Role.SUPPORT_AGENT) {
                Join<Ticket, Employee> assignedJoin = root.join("assignedToEmployee", JoinType.LEFT);
                return cb.or(
                        cb.equal(assignedJoin.get("employeeId"), current.getEmployeeId()),
                        cb.equal(root.get("employee").get("employeeId"), current.getEmployeeId())
                );
            }
            return cb.equal(root.get("employee").get("employeeId"), current.getEmployeeId());
        };
    }

    public static Specification<Ticket> withFilters(String search,
                                                    String status,
                                                    String priority,
                                                    String category,
                                                    Long employeeId,
                                                    Long assignedTo,
                                                    LocalDateTime fromDateTime,
                                                    LocalDateTime toDateTime) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(search)) {
                String pattern = "%" + escapeLikePattern(search.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\')
                ));
            }

            if (hasText(status)) {
                String trimmed = status.trim();
                if (isDigits(trimmed)) {
                    predicates.add(cb.equal(root.get("status").get("statusId"), Long.parseLong(trimmed)));
                } else {
                    predicates.add(cb.equal(
                            cb.lower(root.get("status").get("statusName")),
                            trimmed.toLowerCase(Locale.ROOT)
                    ));
                }
            }

            if (hasText(priority)) {
                String trimmed = priority.trim();
                if (isDigits(trimmed)) {
                    predicates.add(cb.equal(root.get("priority").get("priorityId"), Long.parseLong(trimmed)));
                } else {
                    predicates.add(cb.equal(
                            cb.lower(root.get("priority").get("priorityName")),
                            trimmed.toLowerCase(Locale.ROOT)
                    ));
                }
            }

            if (hasText(category)) {
                String trimmed = category.trim();
                if (isDigits(trimmed)) {
                    predicates.add(cb.equal(root.get("category").get("categoryId"), Long.parseLong(trimmed)));
                } else {
                    predicates.add(cb.equal(
                            cb.lower(root.get("category").get("categoryName")),
                            trimmed.toLowerCase(Locale.ROOT)
                    ));
                }
            }

            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("employeeId"), employeeId));
            }

            if (assignedTo != null) {
                predicates.add(cb.equal(root.get("assignedToEmployee").get("employeeId"), assignedTo));
            }

            if (fromDateTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDateTime));
            }

            if (toDateTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDateTime));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isDigits(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    private static String escapeLikePattern(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
