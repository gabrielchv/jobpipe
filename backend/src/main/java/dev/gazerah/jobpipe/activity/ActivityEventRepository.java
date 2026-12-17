package dev.gazerah.jobpipe.activity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, Long> {

    List<ActivityEvent> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    /**
     * Applications that already had an event of this type since {@code since}.
     *
     * Used by the reminder job to avoid sending the same follow-up every day for
     * an application the user has not touched yet.
     */
    @Query("""
            select distinct a.applicationId from ActivityEvent a
            where a.type = :type
              and a.createdAt >= :since
              and a.applicationId in :applicationIds
            """)
    Collection<Long> findApplicationIdsWithActivitySince(@Param("type") ActivityType type,
                                                         @Param("since") Instant since,
                                                         @Param("applicationIds") Collection<Long> applicationIds);
}
