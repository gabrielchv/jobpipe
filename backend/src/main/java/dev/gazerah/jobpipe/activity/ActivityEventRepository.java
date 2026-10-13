package dev.gazerah.jobpipe.activity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, Long> {

    List<ActivityEvent> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);
}
