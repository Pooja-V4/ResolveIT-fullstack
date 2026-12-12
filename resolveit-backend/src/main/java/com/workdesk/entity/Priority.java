package com.workdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * JPA lookup entity mapped to the {@code priorities} table.
 */
@Entity
@Table(name = "priorities")
public class Priority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "priority_id")
    private Long priorityId;

    @Column(name = "priority_name", nullable = false, unique = true, length = 20)
    private String priorityName;

    @OneToMany(mappedBy = "priority", fetch = FetchType.LAZY)
    private List<Ticket> tickets = new ArrayList<>();

    public Priority() {
    }

    public Priority(String priorityName) {
        this.priorityName = priorityName;
    }

    public Long getPriorityId() {
        return priorityId;
    }

    public void setPriorityId(Long priorityId) {
        this.priorityId = priorityId;
    }

    public String getPriorityName() {
        return priorityName;
    }

    public void setPriorityName(String priorityName) {
        this.priorityName = priorityName;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Priority other)) {
            return false;
        }
        return priorityId != null && Objects.equals(priorityId, other.priorityId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
