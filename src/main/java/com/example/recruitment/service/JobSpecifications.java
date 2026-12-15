package com.example.recruitment.service;

import com.example.recruitment.dto.JobFilter;
import com.example.recruitment.entity.Company;
import com.example.recruitment.entity.Job;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class JobSpecifications {

    private JobSpecifications() {
    }

    static Specification<Job> withFilters(JobFilter filter) {
        return (root, query, criteriaBuilder) -> {
            if (filter == null) {
                return criteriaBuilder.conjunction();
            }

            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(filter.keyword())) {
                String pattern = likePattern(filter.keyword());
                Join<Job, Company> company = root.join("company", JoinType.LEFT);
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern, '\\'),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern, '\\'),
                        criteriaBuilder.like(criteriaBuilder.lower(company.get("name")), pattern, '\\')
                ));
            }

            if (StringUtils.hasText(filter.location())) {
                String pattern = likePattern(filter.location());
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("location")), pattern, '\\'));
            }

            if (filter.status() != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), filter.status()));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String likePattern(String value) {
        String escaped = value.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
