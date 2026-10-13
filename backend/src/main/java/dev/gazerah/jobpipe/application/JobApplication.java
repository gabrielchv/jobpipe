package dev.gazerah.jobpipe.application;

import dev.gazerah.jobpipe.common.BaseEntity;
import dev.gazerah.jobpipe.common.IllegalTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "job_application")
public class JobApplication extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String company;

    @Column(nullable = false)
    private String role;

    @Column(length = 2048)
    private String url;

    private String location;

    private String salary;

    @Column(columnDefinition = "text")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ApplicationStatus status;

    @Column(name = "applied_at", nullable = false, columnDefinition = "timestamptz")
    private Instant appliedAt;

    @Column(name = "last_contact_at", columnDefinition = "timestamptz")
    private Instant lastContactAt;

    protected JobApplication() {
    }

    public JobApplication(Long userId, String company, String role, String url,
                          String location, String salary, String notes, Instant appliedAt) {
        this.userId = userId;
        this.company = company;
        this.role = role;
        this.url = url;
        this.location = location;
        this.salary = salary;
        this.notes = notes;
        this.status = ApplicationStatus.APPLIED;
        this.appliedAt = appliedAt == null ? Instant.now() : appliedAt;
    }

    public void changeStatus(ApplicationStatus target) {
        if (this.status == target) {
            return;
        }
        if (!this.status.canTransitionTo(target)) {
            throw new IllegalTransitionException(this.status, target);
        }
        this.status = target;
    }

    public void touchContact(Instant at) {
        this.lastContactAt = at;
    }

    public Long getUserId() {
        return userId;
    }

    public String getCompany() {
        return company;
    }

    public String getRole() {
        return role;
    }

    public String getUrl() {
        return url;
    }

    public String getLocation() {
        return location;
    }

    public String getSalary() {
        return salary;
    }

    public String getNotes() {
        return notes;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }

    public Instant getLastContactAt() {
        return lastContactAt;
    }
}
