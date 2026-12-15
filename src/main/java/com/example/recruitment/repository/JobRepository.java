package com.example.recruitment.repository;

import com.example.recruitment.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    @EntityGraph(attributePaths = "company")
    @Query("select j from Job j where j.id = :id")
    Optional<Job> findDetailedById(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = "company")
    Page<Job> findAll(@Nullable Specification<Job> spec, Pageable pageable);

    boolean existsByCompanyId(Long companyId);
}
