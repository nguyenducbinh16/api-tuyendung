package com.example.recruitment.repository;

import com.example.recruitment.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByJobIdAndEmailIgnoreCase(Long jobId, String email);

    boolean existsByJobId(Long jobId);
}
