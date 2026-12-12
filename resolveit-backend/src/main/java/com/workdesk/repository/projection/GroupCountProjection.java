package com.workdesk.repository.projection;

/**
 * Spring Data projection for database-level {@code GROUP BY} count queries.
 */
public interface GroupCountProjection {

    String getName();

    Long getCount();
}
