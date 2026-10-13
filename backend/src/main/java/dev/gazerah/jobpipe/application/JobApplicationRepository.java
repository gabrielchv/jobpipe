package dev.gazerah.jobpipe.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByUserIdOrderByAppliedAtDesc(Long userId);

    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    @Query("""
            select a from JobApplication a
            where a.lastContactAt is null
              and a.appliedAt < :cutoff
              and a.status in :active
            """)
    List<JobApplication> findNeverContacted(@Param("cutoff") Instant cutoff,
                                            @Param("active") Collection<ApplicationStatus> active);

    @Query("""
            select a from JobApplication a
            where a.lastContactAt < :cutoff
              and a.status in :active
            """)
    List<JobApplication> findStale(@Param("cutoff") Instant cutoff,
                                   @Param("active") Collection<ApplicationStatus> active);
}
