package com.example.recruitment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_applications_job_email",
                columnNames = {"job_id", "email"}
        ),
        indexes = @Index(name = "idx_applications_job_id", columnList = "job_id")
)
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "cv_url", nullable = false, length = 500)
    private String cvUrl;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt;

    protected JobApplication() {
        // Required by JPA.
    }

    public JobApplication(Job job, String fullName, String email, String cvUrl) {
        this.job = job;
        this.fullName = fullName;
        this.email = email;
        this.cvUrl = cvUrl;
        this.appliedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        if (this.appliedAt == null) {
            this.appliedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Job getJob() {
        return job;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getCvUrl() {
        return cvUrl;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }
}
