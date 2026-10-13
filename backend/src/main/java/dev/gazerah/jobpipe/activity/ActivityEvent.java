package dev.gazerah.jobpipe.activity;

import dev.gazerah.jobpipe.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "activity_event")
public class ActivityEvent extends BaseEntity {

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ActivityType type;

    @Column(nullable = false, length = 500)
    private String message;

    protected ActivityEvent() {
    }

    public ActivityEvent(Long applicationId, ActivityType type, String message) {
        this.applicationId = applicationId;
        this.type = type;
        this.message = message;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public ActivityType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
