package com.example.springgithub.repository;

import com.example.springgithub.entity.GitHubRepository;
import org.springframework.data.jpa.domain.Specification;

/**
 * JPA Specifications for building dynamic queries on GitHubRepository.
 * Each method returns a reusable Specification predicate.
 */
public final class GitHubRepositorySpecifications {

    private GitHubRepositorySpecifications() {
        // utility class
    }

    /**
     * Filter by exact programming language (case-insensitive).
     */
    public static Specification<GitHubRepository> hasLanguage(String language) {
        return (root, query, cb) -> cb.equal(cb.lower(root.get("language")), language.toLowerCase());
    }

    /**
     * Filter by minimum stars count.
     */
    public static Specification<GitHubRepository> hasMinStars(Integer minStars) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("stars"), minStars);
    }
}
